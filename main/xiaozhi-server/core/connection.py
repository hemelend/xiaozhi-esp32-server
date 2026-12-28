import os
import sys
import copy
import json
import re
import uuid
import time
import queue
import asyncio
import concurrent.futures
import threading
import traceback
import subprocess
import websockets
import opuslib_next
import numpy as np

from core.utils.util import (
    extract_json_from_string,
    check_vad_update,
    check_asr_update,
    filter_sensitive_info,
)
from typing import Dict, Any
from collections import deque
from core.utils.modules_initialize import (
    initialize_modules,
    initialize_tts,
    initialize_asr,
)
from core.handle.reportHandle import report, enqueue_tool_report
from core.utils.report_queue import ReportQueue
from core.providers.tts.default import DefaultTTS
from concurrent.futures import ThreadPoolExecutor
from core.utils.dialogue import Message, Dialogue
from core.providers.asr.dto.dto import InterfaceType
from core.handle.textHandle import handleTextMessage
from core.handle.sendAudioHandle import send_tts_message
from core.providers.tools.unified_tool_handler import UnifiedToolHandler
from plugins_func.loadplugins import auto_import_modules
from plugins_func.register import Action, ActionResponse, all_function_registry, module_func_map
from core.auth import AuthenticationError
from config.config_loader import get_private_config_from_api
from core.providers.tts.dto.dto import ContentType, TTSMessageDTO, SentenceType
from config.logger import setup_logging, build_module_string, create_connection_logger
from config.manage_api_client import DeviceNotFoundException, DeviceBindException, generate_and_save_chat_title
from core.utils.prompt_manager import PromptManager
from core.utils.voiceprint_provider import VoiceprintProvider, UNKNOWN_SPEAKER_NAME
from core.utils.util import get_system_error_response
from core.utils import textUtils


TAG = __name__

# 未就绪期间最多缓冲约 15 秒音频（16k/16bit 单声道），超出丢最旧帧
PENDING_AUDIO_MAX_BYTES = 15 * 32000

# ASR 未能加载时下发给设备的提示
ASR_UNAVAILABLE_NOTICE = "语音识别暂不可用，请查看服务端日志"

auto_import_modules("plugins_func.functions")


class TTSException(RuntimeError):
    pass

# Definition of the direct_answer virtual tool.
# This is a routing mechanism, not a real tool: it changes the choice from whether to
# call a tool into which tool to call, preventing small models from triggering real tools by mistake.
DIRECT_ANSWER_TOOL = {
    "type": "function",
    "function": {
        "name": "direct_answer",
        "description": "This option is used to respond directly to a user request when it does not match any other tool. Write reply inresponseParameters。",
        "parameters": {
            "type": "object",
            "properties": {
                "response": {
                    "type": "string",
                    "description": "You reply to the complete user content.",
                },
            },
            "required": ["response"],
        },
    },
}


class ConnectionHandler:
    def __init__(
            self,
            config: Dict[str, Any],
            _vad,
            _asr,
            _llm,
            _memory,
            _intent,
            server=None,
    ):
        self.common_config = config
        self.config = copy.deepcopy(config)
        self.session_id = str(uuid.uuid4())
        self.logger = setup_logging()
        self.server = server  # Keep a reference to the server instance.

        self.need_bind = False  # Whether the device needs to be bound.
        self.bind_completed_event = asyncio.Event()
        self.bind_code = None  # Verification code for binding a device.
        self.last_bind_prompt_time = 0  # Timestamp (seconds) of the last binding prompt.
        self.bind_prompt_interval = 60  # Interval between binding prompts (seconds).

        self.read_config_from_api = self.config.get("read_config_from_api", False)

        self.websocket: websockets.ServerConnection | None = None
        self.headers = None
        self.device_id = None
        self.client_ip = None
        self.prompt = None
        self.welcome_msg = None
        self.max_output_size = 0
        self.chat_history_conf = 0
        self.audio_format = "opus"
        self.sample_rate = 24000  # 下行采样率，连接建立后取配置值

        # Client state.
        self.client_abort = False
        self.client_is_speaking = False
        self.client_listen_mode = "auto"
        self.client_aec = False  # Whether server-side AEC is enabled.

        # Thread and task state.
        self.loop = None  # The running event loop is set in handle_connection.
        self.stop_event = threading.Event()
        self.executor = ThreadPoolExecutor(max_workers=5)

        # 添加上报线程池
        self.report_queue = ReportQueue()
        self.report_thread = None
        # Adjust ASR and TTS reporting here if needed; both are enabled by default.
        self.report_asr_enable = self.read_config_from_api
        self.report_tts_enable = self.read_config_from_api

        # Dependencies.
        self.vad = None
        self.asr = None
        self.tts = None
        self._asr = _asr
        self._vad = _vad
        self.llm = _llm
        self.memory = _memory
        self.intent = _intent

        # Manage voiceprint recognition separately for each connection.
        self.voiceprint_provider = None

        # VAD-related variables.
        self.client_audio_buffer = bytearray()
        self._pcm_odd_logged = False  # 奇数日志只记一次
        self.client_have_voice = False
        self.client_voice_window = deque(maxlen=5)
        self.first_activity_time = 0.0  # Time of first activity (milliseconds).
        self.last_activity_time = 0.0  # Shared activity timestamp (milliseconds).
        self.vad_last_voice_time = 0.0  # Time the user last spoke (milliseconds).
        self.client_voice_stop = False
        self.last_is_voice = False

        # ASR-related variables.
        # Deployments may use a shared local ASR instance, so do not expose these
        # variables to the shared ASR. Define ASR-related state here as connection-private.
        self.asr_audio = []  # List of PCM frames shared by VAD and ASR.
        self.asr_audio_queue = queue.Queue()
        self._asr_ready = False  # 未就绪期间缓冲音频帧
        self._asr_load_failed = False  # 初始化已失败（区别于仍在加载）
        self._pending_audio_bytes = 0  # 未就绪阶段已缓冲的音频字节数
        self._pending_audio_lock = threading.Lock()
        self._pending_voice_stop = False  # 未就绪阶段收到的 stop，就绪后补识别
        self.current_speaker = None  # 当前说话人展示名
        self.introduced_speakers = set()  # 已"首次引入"的说话人，控制只在首轮带名字
        self.system_introduced_speakers = set()  # 已在 system 注入过身份的说话人，控制 system 身份只首轮出现

        # LLM-related variables.
        self.dialogue = Dialogue()

        # TTS-related variables.
        self.sentence_id = None
        # Handle TTS responses that contain no text.
        self.tts_MessageText = ""

        # IoT-related variables.
        self.iot_descriptors = {}
        self.func_handler = None

        self.cmd_exit = self.config["exit_commands"]

        # Whether to close the connection after the chat ends.
        self.close_after_chat = False
        self.load_function_plugin = False
        self.intent_type = "nointent"

        self.timeout_seconds = (
                int(self.config.get("close_connection_no_voice_time", 120)) + 60
        )  # Add 60 seconds after the initial timeout before closing the connection again.
        self.timeout_task = None

        # {"mcp":true} indicates that MCP is enabled.
        self.features = None

        # Mark whether the connection came from MQTT.
        self.conn_from_mqtt_gateway = False

        # Initialize the prompt manager.
        self.prompt_manager = PromptManager(self.config, self.logger)

        # Initialize call state.
        self.calling = False
        # Mark whether the current mode is handling an incoming call.
        self.incoming_call = None

    async def handle_connection(self, ws: websockets.ServerConnection):
        try:
            # Get the running event loop (must be called in an asynchronous context).
            self.loop = asyncio.get_running_loop()

            # Get and validate the headers.
            self.headers = dict(ws.request.headers)
            real_ip = self.headers.get("x-real-ip") or self.headers.get(
                "x-forwarded-for"
            )
            if real_ip:
                self.client_ip = real_ip.split(",")[0].strip()
            else:
                self.client_ip = ws.remote_address[0]
            self.logger.bind(tag=TAG).info(
                f"{self.client_ip} conn - Headers: {self.headers}"
            )

            self.device_id = self.headers.get("device-id", None)

            # Authentication succeeded; continue processing.
            self.websocket = ws

            # Check whether this is an MQTT connection.
            request_path = ws.request.path
            self.conn_from_mqtt_gateway = request_path.endswith("?from=mqtt_gateway")
            if self.conn_from_mqtt_gateway:
                self.logger.bind(tag=TAG).info("Connection from:MQTTGateway")

            # Initialize activity timestamps.
            self.first_activity_time = time.time() * 1000
            self.last_activity_time = time.time() * 1000

            # Start the timeout-check task.
            self.timeout_task = asyncio.create_task(self._check_timeout())

            # Start the AEC cache cleanup task.
            self._aec_cache_cleanup_task = asyncio.create_task(self._check_aec_cache_expiry())

            # config 已是连接级 deepcopy，浅拷贝仅隔离顶层键
            self.welcome_msg = {**self.config["xiaozhi"], "session_id": self.session_id}

            # Read the sample rate from the configuration.
            self.sample_rate = self.welcome_msg["audio_params"]["sample_rate"]
            self.logger.bind(tag=TAG).info(f"Configure output audio sampling rate: {self.sample_rate}")

            # Initialize configuration and components in the background without blocking the main loop.
            asyncio.create_task(self._background_initialize())

            try:
                async for message in self.websocket:
                    await self._route_message(message)
            except websockets.exceptions.ConnectionClosed:
                self.logger.bind(tag=TAG).info("Client Disconnect")

        except AuthenticationError as e:
            self.logger.bind(tag=TAG).error(f"Authentication failed: {str(e)}")
            return
        except Exception as e:
            stack_trace = traceback.format_exc()
            self.logger.bind(tag=TAG).error(f"Connection error: {str(e)}-{stack_trace}")
            return
        finally:
            try:
                await self._save_and_close(ws)
            except Exception as final_error:
                self.logger.bind(tag=TAG).error(f"Error while finally cleaning: {final_error}")
                # Ensure the connection is closed even if saving memory fails.
                try:
                    await self.close(ws)
                except Exception as close_error:
                    self.logger.bind(tag=TAG).error(
                        f"Error forcibly closing connection: {close_error}"
                    )

    async def _save_and_close(self, ws):
        """Save memory and close the connection."""
        try:
            # Daemon thread 1: generate a title independently of the memory model.
            # Generate a title only when chat_history reporting is enabled on the server;
            # otherwise, the server cannot look up the corresponding agent/chat_history
            # by session_id and raises an "agent not found" error.
            if self.session_id and self.chat_history_conf != 0:
                def generate_title_task():
                    try:
                        loop = asyncio.new_event_loop()
                        asyncio.set_event_loop(loop)
                        loop.run_until_complete(
                            generate_and_save_chat_title(self.session_id)
                        )
                    except Exception as e:
                        self.logger.bind(tag=TAG).error(f"Failed to generate title: {e}")
                    finally:
                        try:
                            loop.close()
                        except Exception:
                            pass

                threading.Thread(target=generate_title_task, daemon=True).start()

            # Daemon thread 2: save memory using the legacy flow (memory only, no title).
            if self.memory:
                # Save memory asynchronously in a thread pool.
                def save_memory_task():
                    try:
                        # Create a new event loop to avoid conflicts with the main loop.
                        loop = asyncio.new_event_loop()
                        asyncio.set_event_loop(loop)
                        loop.run_until_complete(
                            self.memory.save_memory(
                                self.dialogue.dialogue, self.session_id
                            )
                        )
                    except Exception as e:
                        self.logger.bind(tag=TAG).error(f"Memory Save Failed: {e}")
                    finally:
                        try:
                            loop.close()
                        except Exception:
                            pass

                # Start a thread to save memory without waiting for it to finish.
                threading.Thread(target=save_memory_task, daemon=True).start()
        except Exception as e:
            self.logger.bind(tag=TAG).error(f"Memory Save Failed: {e}")
        finally:
            # Close the connection immediately without waiting for memory saving to finish.
            try:
                await self.close(ws)
            except Exception as close_error:
                self.logger.bind(tag=TAG).error(
                    f"Failed to close connection after saving memory: {close_error}"
                )

    async def _discard_message_with_bind_prompt(self):
        """Discard the message and check whether to play a binding prompt."""
        current_time = time.time()
        # Check whether it is time to play a binding prompt.
        if current_time - self.last_bind_prompt_time >= self.bind_prompt_interval:
            self.last_bind_prompt_time = current_time
            # Reuse the existing binding-prompt logic.
            from core.handle.receiveAudioHandle import check_bind_device

            asyncio.create_task(check_bind_device(self))

    async def _route_message(self, message):
        """消息路由"""
        # hello 先于绑定门禁放行
        if not self.bind_completed_event.is_set() or self.need_bind:
            if isinstance(message, str) and message.lstrip().startswith("{"):
                try:
                    parsed = json.loads(message)
                except json.JSONDecodeError:
                    parsed = None
                if isinstance(parsed, dict) and parsed.get("type") == "hello":
                    await handleTextMessage(self, message)
                    return

        # 检查是否已经获取到真实的绑定状态
        if not self.bind_completed_event.is_set():
            # The actual status is not available yet; wait for it or time out.
            try:
                await asyncio.wait_for(self.bind_completed_event.wait(), timeout=1)
            except asyncio.TimeoutError:
                # Discard the message if the actual status is still unavailable after the timeout.
                await self._discard_message_with_bind_prompt()
                return

        # The actual status is available; check whether binding is required.
        if self.need_bind:
            # Discard the message if binding is required.
            await self._discard_message_with_bind_prompt()
            return

        # Binding is not required; continue processing the message.

        if isinstance(message, str):
            await handleTextMessage(self, message)
        elif isinstance(message, bytes):
            # 处理来自MQTT网关的音频包
            if self.conn_from_mqtt_gateway and len(message) >= 16:
                handled = await self._process_mqtt_audio_message(message)
                if handled:
                    return

            # web 裸 PCM 上行（16k s16le），跳过 Opus 解码
            if self.audio_format == "pcm":
                self._enqueue_pcm_uplink(message)
                return

            # 入口处直接解码PCM，避免VAD和ASR重复解码
            pcm_frame = self._decode_opus_packet(message)
            if pcm_frame:
                self._enqueue_audio_frame(pcm_frame)

    def _enqueue_pcm_uplink(self, pcm_frame: bytes):
        """PCM 上行校验：裁掉奇数尾字节（只记一次日志），超长帧丢弃"""
        if not pcm_frame:
            return
        if len(pcm_frame) > 32000:  # 约 1s（16k s16le），超出视为异常流
            self.logger.bind(tag=TAG).warning(
                f"PCM 上行帧超限丢弃: {len(pcm_frame)}B"
            )
            return
        if len(pcm_frame) % 2:
            if not self._pcm_odd_logged:
                self._pcm_odd_logged = True
                self.logger.bind(tag=TAG).debug("PCM 上行奇数长度，裁掉尾字节")
            pcm_frame = pcm_frame[:-1]
            if not pcm_frame:
                return
        self._enqueue_audio_frame(pcm_frame)

    def _enqueue_audio_frame(self, pcm_frame: bytes):
        """未就绪时缓冲，只保留最近约 15 秒；就绪后直接交给消费线程。"""
        if self._asr_ready:
            self.asr_audio_queue.put(pcm_frame)
            return
        with self._pending_audio_lock:
            while self._pending_audio_bytes + len(pcm_frame) > PENDING_AUDIO_MAX_BYTES:
                try:
                    dropped = self.asr_audio_queue.get_nowait()
                except queue.Empty:
                    break
                self._pending_audio_bytes = max(
                    0, self._pending_audio_bytes - len(dropped)
                )
            self.asr_audio_queue.put(pcm_frame)
            self._pending_audio_bytes += len(pcm_frame)

    def _mark_asr_ready(self):
        """停止缓冲，暂存的帧交给消费线程。"""
        with self._pending_audio_lock:
            self._asr_ready = True
            self._pending_audio_bytes = 0

    def discard_queued_audio(self):
        """丢弃尚未消费的音频帧与待补 stop。"""
        with self._pending_audio_lock:
            while True:
                try:
                    self.asr_audio_queue.get_nowait()
                except queue.Empty:
                    break
            self._pending_audio_bytes = 0
        self._pending_voice_stop = False

    def mark_pending_voice_stop(self):
        """ASR 未就绪时记下 stop，就绪且缓冲排空后补一次识别。"""
        if self._pending_voice_stop:
            return
        self._pending_voice_stop = True
        self.logger.bind(tag=TAG).warning("ASR 未就绪，已暂存本次语音停止事件")

    def flush_pending_voice_stop(self):
        """缓冲排空后补做一次 stop。"""
        if not self._pending_voice_stop or self.asr is None:
            return
        if not self.asr_audio_queue.empty():
            return
        self._pending_voice_stop = False

        if self.asr.interface_type == InterfaceType.STREAM:
            asyncio.run_coroutine_threadsafe(self.asr._send_stop_request(), self.loop)
            return

        audio = self.asr_audio.copy()
        self.reset_audio_states()
        if audio:
            asyncio.run_coroutine_threadsafe(
                self.asr.handle_voice_stop(self, audio), self.loop
            )

    async def _process_mqtt_audio_message(self, message):
        """
        Process an audio message from the MQTT gateway: parse the 16-byte header, extract
        the audio data, and apply AEC before queuing it.

        Args:
            message: Audio message containing a header.

        Returns:
            bool: Whether the message was processed successfully.
        """
        try:
            # Parse the timestamp.
            timestamp = int.from_bytes(message[8:12], "big")

            audio_data = message[16:]
            if self.audio_format == "pcm":
                # 裸 PCM 上行：AEC 后经校验入队
                if len(audio_data) % 2:
                    audio_data = audio_data[:-1]
                if timestamp > 0 and self.client_aec:
                    audio_data = self._apply_aec(timestamp, audio_data)
                self._enqueue_pcm_uplink(audio_data)
                return True
            pcm_frame = self._decode_opus_packet(audio_data)
            if not pcm_frame:
                return True

            # Apply AEC if timestamp > 0 and AEC is enabled.
            if timestamp > 0 and self.client_aec:
                pcm_frame = self._apply_aec(timestamp, pcm_frame)

            self._enqueue_audio_frame(pcm_frame)
            return True
        except Exception as e:
            self.logger.bind(tag=TAG).error(f"ParsingWebSocketAudio package failed: {e}")

        # Processing failed; return False to indicate that normal processing should continue.
        return False

    def _apply_aec(self, timestamp: int, pcm_frame: bytes) -> bytes:
        """Apply AEC using cross-correlation delay estimation, Wiener filtering, and spectral subtraction."""
        try:
            if not pcm_frame or len(pcm_frame) == 0:
                return pcm_frame

            if not hasattr(self, "aec_audio_cache") or not self.aec_audio_cache:
                return pcm_frame

            mic_audio = np.frombuffer(pcm_frame, dtype=np.int16).astype(np.float32)
            mic_rms = np.sqrt(np.mean(mic_audio ** 2))

            if mic_rms < 100:
                return pcm_frame

            sorted_timestamps = sorted(self.aec_audio_cache.keys())
            if len(sorted_timestamps) < 2:
                return pcm_frame

            # ========== Match the reference frame using log-power spectra ==========
            n = len(mic_audio)

            # Use the closest timestamp as the starting point.
            closest_idx = min(range(len(sorted_timestamps)), key=lambda i: abs(sorted_timestamps[i] - timestamp))

            # Precompute mic_audio's log-power spectrum for reuse in the loop, avoiding repeated FFTs.
            mic_window = np.hanning(n)
            mic_fft = np.fft.rfft(mic_audio * mic_window)
            mic_psd = np.abs(mic_fft) ** 2
            mic_log_psd = 10 * np.log10(mic_psd + 1e-8)
            mic_P_xx = np.dot(mic_log_psd, mic_log_psd)

            # Find the best frame by matching log-power spectra; search two frames on either side.
            best_corr = -1
            best_ref_idx = closest_idx
            best_ref_rms = 0.0

            for offset in range(-2, 3):  # T-2, T-1, T, T+1, T+2
                test_idx = closest_idx + offset
                if test_idx < 0 or test_idx >= len(sorted_timestamps):
                    continue
                test_ts = sorted_timestamps[test_idx]
                test_ref = np.frombuffer(self.aec_audio_cache[test_ts], dtype=np.int16).astype(np.float32)
                test_ref_rms = np.sqrt(np.mean(test_ref ** 2))
                if test_ref_rms < 50:
                    continue

                # Log-power spectrum correlation.
                test_window = np.hanning(len(test_ref))
                test_fft = np.fft.rfft(test_ref * test_window)
                test_psd = np.abs(test_fft) ** 2
                test_log_psd = 10 * np.log10(test_psd + 1e-8)
                P_xy = np.dot(mic_log_psd, test_log_psd)
                P_yy = np.dot(test_log_psd, test_log_psd)
                corr = abs(P_xy) / (np.sqrt(mic_P_xx) * np.sqrt(P_yy) + 1e-8)

                if corr > best_corr:
                    best_corr = corr
                    best_ref_idx = test_idx
                    best_ref_rms = test_ref_rms

            best_ts = sorted_timestamps[best_ref_idx]
            best_ref = np.frombuffer(self.aec_audio_cache[best_ts], dtype=np.int16).astype(np.float32)
            ref_rms = best_ref_rms

            if ref_rms < 50:
                return pcm_frame

            # Align the reference signal by taking a segment of the same length.
            aligned_ref = best_ref[:n]
            if len(aligned_ref) < n:
                aligned_ref = np.pad(aligned_ref, (0, n - len(aligned_ref)))

            # ========== Frequency-domain AEC processing (spectral subtraction) ==========
            # The acoustic path distorts the phase of time-domain signals, resulting in
            # low time-domain correlation and an inconsistent sign for P_xy.
            # Frequency-domain magnitude spectra are phase-independent, and their
            # log-power spectrum correlation remains stable above 0.97.
            # Formula: result_mag = max(|mic_fft| - |ref_fft| * scale * coef, 0)

            mic_mag = np.abs(mic_fft)
            mic_phase = np.angle(mic_fft)
            ref_fft = np.fft.rfft(aligned_ref * np.hanning(n))
            ref_mag = np.abs(ref_fft)

            # Calculate the echo ratio, scale, in the frequency domain.
            scale = np.sum(mic_mag * ref_mag) / (np.dot(ref_mag, ref_mag) + 1e-8)

            # Adapt the coefficient dynamically based on scale and coherence.
            # A larger scale (stronger echo) or higher coherence (better match)
            # increases coef.
            raw_coef = 1.0 + scale * 3 + (best_corr - 0.97) * 30
            coef = max(0.5, min(3.0, raw_coef))

            # Spectral subtraction (over-subtraction with half-wave rectification).
            echo_mag = ref_mag * scale * coef
            result_mag = np.maximum(mic_mag - echo_mag * 1.5, mic_mag * 0.1)

            # Preserve the phase when reconstructing the signal.
            result_fft = result_mag * np.exp(1j * mic_phase)
            output = np.fft.irfft(result_fft, n)

            # Further suppress high-confidence pure echo so VAD will not detect it.
            if best_corr >= 0.97 and ref_rms > 500:
                output = output * 0.3

            # Post-process: clamp the amplitude.
            output = np.clip(output, -32768, 32767)

            # Convert to bytes.
            result = output.astype(np.int16).tobytes()

            return result

        except Exception as e:
            self.logger.bind(tag=TAG).warning(f"[AEC] Process failed: {e}")
            return pcm_frame

    def _decode_opus_packet(self, opus_packet: bytes) -> bytes:
        """
        Decode an Opus packet to PCM data.

        Args:
            opus_packet: Opus-encoded audio data.

        Returns:
            bytes: Decoded PCM data, or None on failure.
        """
        try:
            if not opus_packet or len(opus_packet) == 0:
                return None

            self._init_connection_state(self)
            pcm_frame = self._connection_opus_decoder.decode(opus_packet, 960)
            return pcm_frame
        except Exception as e:
            self.logger.bind(tag=TAG).debug(f"OpusDecoding failed: {e}")
            return None

    def _init_connection_state(self, conn):
        """Initialize an Opus decoder dedicated to this connection."""
        if not hasattr(conn, "_connection_opus_decoder"):
            conn._connection_opus_decoder = opuslib_next.Decoder(16000, 1)

    async def handle_restart(self, message):
        """Handle a server restart request."""
        try:

            self.logger.bind(tag=TAG).info("We've received a reboot order from the server....")

            # Send an acknowledgment response.
            await self.websocket.send(
                json.dumps(
                    {
                        "type": "server",
                        "status": "success",
                        "message": "Restarting server...",
                        "content": {"action": "restart"},
                    }
                )
            )

            # Restart asynchronously.
            def restart_server():
                """Perform the restart."""
                time.sleep(1)
                self.logger.bind(tag=TAG).info("Execute Server Restart...")
                subprocess.Popen(
                    [sys.executable, "app.py"],
                    stdin=sys.stdin,
                    stdout=sys.stdout,
                    stderr=sys.stderr,
                    start_new_session=True,
                )
                os._exit(0)

            # Restart in a thread to avoid blocking the event loop.
            threading.Thread(target=restart_server, daemon=True).start()

        except Exception as e:
            self.logger.bind(tag=TAG).error(f"Restart Failed: {str(e)}")
            await self.websocket.send(
                json.dumps(
                    {
                        "type": "server",
                        "status": "error",
                        "message": f"Restart failed: {str(e)}",
                        "content": {"action": "restart"},
                    }
                )
            )

    def _initialize_components(self):
        try:
            if self.tts is None:
                self.tts = self._initialize_tts()
            # Open the speech synthesis channel.
            asyncio.run_coroutine_threadsafe(
                self.tts.open_audio_channels(self), self.loop
            )
            if self.need_bind:
                self.bind_completed_event.set()
                return
            self.selected_module_str = build_module_string(
                self.config.get("selected_module", {})
            )
            self.logger = create_connection_logger(self.selected_module_str)

            """Initialize components."""
            if self.config.get("prompt") is not None:
                user_prompt = self.config["prompt"]
                # Initialize with a short prompt.
                prompt = self.prompt_manager.get_quick_prompt(user_prompt)
                self.change_system_prompt(prompt)
                self.logger.bind(tag=TAG).info(
                    f"Quick Initialization Component: promptSuccess {prompt[:50]}..."
                )

            """Initialize local components."""
            if self.vad is None:
                self.vad = self._vad
            if self.asr is None:
                try:
                    self.asr = self._initialize_asr()
                except Exception as e:
                    # 配置错误同样按不可用降级
                    self.logger.bind(tag=TAG).error(f"ASR 初始化异常: {e}")
            if self.asr is None:
                self._asr_load_failed = True
                self.logger.bind(tag=TAG).error(
                    "ASR 未就绪，本次连接无法进行语音识别"
                )
                asyncio.run_coroutine_threadsafe(
                    self._notice_asr_unavailable(), self.loop
                )
            else:
                self._initialize_voiceprint()
                # 先起消费线程再放开缓冲
                asyncio.run_coroutine_threadsafe(
                    self.asr.open_audio_channels(self), self.loop
                )
                self._mark_asr_ready()

            """Load memory."""
            self._initialize_memory()
            """Load intent recognition."""
            self._initialize_intent()
            """Initialize the reporting thread."""
            self._init_report_threads()
            """Update the system prompt."""
            self._init_prompt_enhancement()
            """Inject tool-call few-shot examples (function_call mode only)."""
            self._inject_tool_call_fewshot()

        except Exception as e:
            self.logger.bind(tag=TAG).error(f"Example component failed: {e}")

    async def _notice_asr_unavailable(self):
        """只下发文本，不带 tts start/stop：固件回 Idle 时会清屏。"""
        try:
            await send_tts_message(self, "sentence_start", ASR_UNAVAILABLE_NOTICE)
        except Exception as e:
            self.logger.bind(tag=TAG).warning(f"下发 ASR 不可用提示失败: {e}")

    def _init_prompt_enhancement(self):

        # Update the context information.
        self.prompt_manager.update_context_info(self, self.client_ip)
        enhanced_prompt = self.prompt_manager.build_enhanced_prompt(
            self.config["prompt"],
            self.device_id,
            self.client_ip,
            emoji_enabled=(self.features or {}).get("emoji", True),
        )
        if enhanced_prompt:
            self.change_system_prompt(enhanced_prompt)
            self.logger.bind(tag=TAG).debug("System Hint enhanced")

    def _inject_tool_call_fewshot(self):
        """Inject tool-call few-shot examples into the dialogue history.

        Positive examples (tool-call examples) go before the dynamic system message to
        benefit from prefix caching. Negative examples (direct-answer examples) go after
        the dynamic system message, immediately before the actual user message, so the
        model sees the "do not call a tool" behavior immediately before processing it.
        """
        if self.intent_type != "function_call":
            return
        if not hasattr(self, "func_handler") or self.func_handler is None:
            return

        tools = self.func_handler.get_functions()
        if not tools:
            return

        tool_names = {t.get("function", {}).get("name") for t in tools}

        # === Few-shot examples (is_temporary) ===
        # Demonstrate how direct_answer uses the response parameter to reply in one call.

        # Example 1: direct_answer (put the response in the response parameter; no recursion needed).
        da_tc_id = "fewshot_da_001"
        self.dialogue.put(Message(role="user", content="Tell me a story.", is_temporary=True))
        self.dialogue.put(Message(
            role="assistant",
            tool_calls=[{
                "id": da_tc_id,
                "function": {"arguments": '{"response": "Okay, what kind do you want to hear? Storybooks, adventures, jokes? I’ll talk to you.~"}', "name": "direct_answer"},
                "type": "function", "index": 0,
            }],
            is_temporary=True,
        ))
        self.dialogue.put(Message(
            role="tool", tool_call_id=da_tc_id,
            content="Direct reply received", is_temporary=True,
        ))

        # Example 2: real tool call (handle_exit_intent).
        if "handle_exit_intent" in tool_names:
            tc_id = "fewshot_exit_001"
            self.dialogue.put(Message(role="user", content="Bye.", is_temporary=True))
            self.dialogue.put(Message(
                role="assistant",
                tool_calls=[{
                    "id": tc_id,
                    "function": {"arguments": '{"say_goodbye": "See you later.~"}', "name": "handle_exit_intent"},
                    "type": "function", "index": 0,
                }],
                is_temporary=True,
            ))
            self.dialogue.put(Message(
                role="tool", tool_call_id=tc_id,
                content="Withdrawal intention processed", is_temporary=True,
            ))
            self.dialogue.put(Message(
                role="assistant", content="See you later.~", is_temporary=True,
            ))

        self.logger.bind(tag=TAG).debug("Injected Tool Call few-shot Example:")

    def _init_report_threads(self):
        """Initialize the ASR and TTS reporting thread."""
        if not self.read_config_from_api or self.need_bind:
            return
        if self.chat_history_conf == 0:
            return
        if self.report_thread is None or not self.report_thread.is_alive():
            self.report_thread = threading.Thread(
                target=self._report_worker, daemon=True
            )
            self.report_thread.start()
            self.logger.bind(tag=TAG).info("TTSReporting process started.")

    def _initialize_tts(self):
        """Initialize TTS."""
        tts = None
        if not self.need_bind:
            tts = initialize_tts(self.config)

        if tts is None:
            tts = DefaultTTS(self.config, delete_audio_file=True)

        return tts

    def _initialize_asr(self):
        """Initialize ASR."""
        if (
                self._asr is not None
                and hasattr(self._asr, "interface_type")
                and self._asr.interface_type == InterfaceType.LOCAL
        ):
            # Return the shared ASR directly if it is a local service.
            # A single local ASR instance can be shared by multiple connections.
            asr = self._asr
        else:
            # Initialize a new instance if the shared ASR is a remote service.
            # Remote ASR uses a WebSocket connection and a receiver thread, so each
            # connection needs its own instance.
            asr = initialize_asr(self.config)

        return asr

    def _initialize_voiceprint(self):
        """Initialize voiceprint recognition for the current connection."""
        try:
            voiceprint_config = self.config.get("voiceprint", {})
            if voiceprint_config:
                voiceprint_provider = VoiceprintProvider(voiceprint_config)
                if voiceprint_provider is not None and voiceprint_provider.enabled:
                    self.voiceprint_provider = voiceprint_provider
                    self.logger.bind(tag=TAG).info("Soundprint recognition is dynamic when connected")
                else:
                    self.logger.bind(tag=TAG).debug("Soundprint recognition enabled but not fully configured")
            else:
                self.logger.bind(tag=TAG).info("Soundprint recognition not enabled")
        except Exception as e:
            self.logger.bind(tag=TAG).warning(f"Initialisation of voiceprint recognition failed: {str(e)}")

    async def _background_initialize(self):
        """Initialize configuration and components in the background without blocking the main loop."""
        try:
            # Retrieve the personalized configuration asynchronously.
            await self._initialize_private_config_async()
            # Initialize components in the thread pool.
            self.executor.submit(self._initialize_components)
        except Exception as e:
            self.logger.bind(tag=TAG).error(f"Backstage initialization failed: {e}")

    async def _initialize_private_config_async(self):
        """Retrieve personalized configuration asynchronously without blocking the main loop."""
        if not self.read_config_from_api:
            self.need_bind = False
            self.bind_completed_event.set()
            return
        try:
            begin_time = time.time()
            private_config = await get_private_config_from_api(
                self.config,
                self.headers.get("device-id"),
                self.headers.get("client-id", self.headers.get("device-id")),
            )
            private_config["delete_audio"] = bool(self.config.get("delete_audio", True))
            private_config["tts_timeout"] = self.config.get("tts_timeout", 15)
            self.logger.bind(tag=TAG).info(
                f"{time.time() - begin_time} In seconds, step to differential configuration successful: {json.dumps(filter_sensitive_info(private_config), ensure_ascii=False)}"
            )
            self.need_bind = False
            self.bind_completed_event.set()
        except DeviceNotFoundException as e:
            self.need_bind = True
            private_config = {}
        except DeviceBindException as e:
            self.need_bind = True
            self.bind_code = e.bind_code
            private_config = {}
        except Exception as e:
            self.need_bind = True
            self.logger.bind(tag=TAG).error(f"Step to differential configuration failed: {e}")
            private_config = {}

        init_llm, init_tts, init_memory, init_intent = (
            False,
            False,
            False,
            False,
        )

        init_vad = check_vad_update(self.common_config, private_config)
        init_asr = check_asr_update(self.common_config, private_config)

        if init_vad:
            self.config["VAD"] = private_config["VAD"]
            self.config["selected_module"]["VAD"] = private_config["selected_module"][
                "VAD"
            ]
        if init_asr:
            self.config["ASR"] = private_config["ASR"]
            self.config["selected_module"]["ASR"] = private_config["selected_module"][
                "ASR"
            ]
        if private_config.get("TTS", None) is not None:
            init_tts = True
            self.config["TTS"] = private_config["TTS"]
            self.config["selected_module"]["TTS"] = private_config["selected_module"][
                "TTS"
            ]
        if private_config.get("LLM", None) is not None:
            init_llm = True
            self.config["LLM"] = private_config["LLM"]
            self.config["selected_module"]["LLM"] = private_config["selected_module"][
                "LLM"
            ]
        if private_config.get("VLLM", None) is not None:
            self.config["VLLM"] = private_config["VLLM"]
            self.config["selected_module"]["VLLM"] = private_config["selected_module"][
                "VLLM"
            ]
        if private_config.get("Memory", None) is not None:
            init_memory = True
            self.config["Memory"] = private_config["Memory"]
            self.config["selected_module"]["Memory"] = private_config[
                "selected_module"
            ]["Memory"]
        if private_config.get("Intent", None) is not None:
            init_intent = True
            self.config["Intent"] = private_config["Intent"]
            model_intent = private_config.get("selected_module", {}).get("Intent", {})
            self.config["selected_module"]["Intent"] = model_intent
            # Load the plugin configuration.
            if model_intent != "Intent_nointent":
                plugin_from_server = private_config.get("plugins", {})
                for plugin, config_str in plugin_from_server.items():
                    plugin_from_server[plugin] = json.loads(config_str)
                # Copy module-level plugin settings to each function name so they can be
                # looked up per function later (for example, descriptions and news_sources).
                for module_name, func_names in module_func_map.items():
                    if module_name in plugin_from_server:
                        module_config = plugin_from_server[module_name]
                        for func_name in func_names:
                            if func_name not in plugin_from_server:
                                plugin_from_server[func_name] = module_config
                self.config["plugins"] = plugin_from_server
                # Expand module-level plugin names into individual function names.
                expanded_functions = []
                for plugin_key in plugin_from_server.keys():
                    if plugin_key in all_function_registry:
                        expanded_functions.append(plugin_key)
                    elif plugin_key in module_func_map:
                        expanded_functions.extend(module_func_map[plugin_key])
                    else:
                        expanded_functions.append(plugin_key)
                self.config["Intent"][self.config["selected_module"]["Intent"]][
                    "functions"
                ] = expanded_functions
        if private_config.get("prompt", None) is not None:
            self.config["prompt"] = private_config["prompt"]
        # Get the voiceprint information.
        if private_config.get("voiceprint", None) is not None:
            self.config["voiceprint"] = private_config["voiceprint"]
        if private_config.get("summaryMemory", None) is not None:
            self.config["summaryMemory"] = private_config["summaryMemory"]
        if private_config.get("device_max_output_size", None) is not None:
            self.max_output_size = int(private_config["device_max_output_size"])
        if private_config.get("chat_history_conf", None) is not None:
            self.chat_history_conf = int(private_config["chat_history_conf"])
        # 旧管理端成功响应缺字段表示不增加限制；已知读取失败不能当作空策略。
        self.config["mcp_server_disabled_tools"] = (
            None if self.need_bind else private_config.get("mcp_server_disabled_tools", {})
        )
        if private_config.get("mcp_endpoint", None) is not None:
            self.config["mcp_endpoint"] = private_config["mcp_endpoint"]
        if private_config.get("mcp_endpoint_disabled_tools", None) is not None:
            self.config["mcp_endpoint_disabled_tools"] = private_config[
                "mcp_endpoint_disabled_tools"
            ]
        if private_config.get("mcp_forward_speaker", None) is not None:
            self.config["mcp_forward_speaker"] = private_config["mcp_forward_speaker"]
        if private_config.get("context_providers", None) is not None:
            self.config["context_providers"] = private_config["context_providers"]

        # Inject replacement words into the TTS module configuration.
        if private_config.get("correct_words", None) is not None:
            select_tts_module = self.config["selected_module"]["TTS"]
            self.config["TTS"][select_tts_module]["correct_words"] = private_config[
                "correct_words"
            ]

        # 用连接自己的池；默认池留给 to_thread 的推理
        if self.executor is None:  # close() 已释放
            return
        try:
            modules = await self.loop.run_in_executor(
                self.executor,
                initialize_modules,
                self.logger,
                private_config,
                init_vad,
                init_asr,
                init_llm,
                init_tts,
                init_memory,
                init_intent,
            )
        except Exception as e:
            self.logger.bind(tag=TAG).error(f"Initializing component failed: {e}")
            modules = {}
        if modules.get("tts", None) is not None:
            self.tts = modules["tts"]
        if modules.get("vad", None) is not None:
            self.vad = modules["vad"]
        if modules.get("asr", None) is not None:
            self.asr = modules["asr"]
        if modules.get("llm", None) is not None:
            self.llm = modules["llm"]
        if modules.get("intent", None) is not None:
            self.intent = modules["intent"]
        if modules.get("memory", None) is not None:
            self.memory = modules["memory"]

    def _initialize_memory(self):
        if self.memory is None:
            return
        """Initialize the memory module."""
        self.memory.init_memory(
            role_id=self.device_id,
            llm=self.llm,
            summary_memory=self.config.get("summaryMemory", None),
            save_to_file=not self.read_config_from_api,
        )

        # Get the memory summarization configuration.
        memory_config = self.config["Memory"]
        memory_type = self.config["Memory"][self.config["selected_module"]["Memory"]][
            "type"
        ]
        # Return immediately when using nomem or mem_report_only.
        if memory_type == "nomem" or memory_type == "mem_report_only":
            return
        # Use mem_local_short mode.
        elif memory_type == "mem_local_short":
            memory_llm_name = memory_config[self.config["selected_module"]["Memory"]][
                "llm"
            ]
            if memory_llm_name and memory_llm_name in self.config["LLM"]:
                # Create a separate LLM instance if one is configured for this purpose.
                from core.utils import llm as llm_utils

                memory_llm_config = self.config["LLM"][memory_llm_name]
                memory_llm_type = memory_llm_config.get("type", memory_llm_name)
                memory_llm = llm_utils.create_instance(
                    memory_llm_type, memory_llm_config
                )
                self.logger.bind(tag=TAG).info(
                    f"Created a special for memory summary.LLM: {memory_llm_name}, Type: {memory_llm_type}"
                )
                self.memory.set_llm(memory_llm)
            else:
                # Otherwise, use the primary LLM.
                self.memory.set_llm(self.llm)
                self.logger.bind(tag=TAG).info("UserLLMAs an intent recognition model.")

    def _initialize_intent(self):
        if self.intent is None:
            return
        self.intent_type = self.config["Intent"][
            self.config["selected_module"]["Intent"]
        ]["type"]
        if self.intent_type == "function_call" or self.intent_type == "intent_llm":
            self.load_function_plugin = True
        """Initialize the intent-recognition module."""
        # Get the intent-recognition configuration.
        intent_config = self.config["Intent"]
        intent_type = self.config["Intent"][self.config["selected_module"]["Intent"]][
            "type"
        ]

        # Return immediately when using nointent.
        if intent_type == "nointent":
            return
        # Use intent_llm mode.
        elif intent_type == "intent_llm":
            intent_llm_name = intent_config[self.config["selected_module"]["Intent"]][
                "llm"
            ]

            if intent_llm_name and intent_llm_name in self.config["LLM"]:
                # Create a separate LLM instance if one is configured for this purpose.
                from core.utils import llm as llm_utils

                intent_llm_config = self.config["LLM"][intent_llm_name]
                intent_llm_type = intent_llm_config.get("type", intent_llm_name)
                intent_llm = llm_utils.create_instance(
                    intent_llm_type, intent_llm_config
                )
                self.logger.bind(tag=TAG).info(
                    f"Created a special purpose for intent recognition.LLM: {intent_llm_name}, Type: {intent_llm_type}"
                )
                self.intent.set_llm(intent_llm)
            else:
                # Otherwise, use the primary LLM.
                self.intent.set_llm(self.llm)
                self.logger.bind(tag=TAG).info("UserLLMAs an intent recognition model.")

        """Load the unified tool handler."""
        self.func_handler = UnifiedToolHandler(self)

        # Initialize the tool handler asynchronously.
        if hasattr(self, "loop") and self.loop:
            asyncio.run_coroutine_threadsafe(self.func_handler._initialize(), self.loop)

    def change_system_prompt(self, prompt):
        self.prompt = prompt
        # Add the system prompt to the context.
        self.dialogue.update_system_message(self.prompt)

    def _turn_cancelled(self, current_sentence_id):
        """本任务对应的轮次已被取消或被新轮次取代。"""
        return self.client_abort or current_sentence_id != self.sentence_id

    def chat(self, query, depth=0, speaker=None, current_sentence_id=None):
        # speaker: 本轮声纹身份快照，随工具调用下传；只有顶层调用（depth=0）
        # 是轮次所有者（生成并登记 sentence_id），递归任务必须沿用传入的原始轮次
        if current_sentence_id is None:
            if depth == 0:
                current_sentence_id = uuid.uuid4().hex
                self.sentence_id = current_sentence_id
            else:
                self.logger.bind(tag=TAG).error(
                    f"递归 chat 缺少 current_sentence_id，depth={depth}，已拒绝执行"
                )
                return None

        if self._turn_cancelled(current_sentence_id):
            return True

        if query is not None:
            self.logger.bind(tag=TAG).info(f"Large model received user message: {query}")

        # At the top level, create a session ID and send a FIRST request.
        if depth == 0:
            self.dialogue.put(Message(role="user", content=query))
            self.tts.tts_text_queue.put(
                TTSMessageDTO(
                    sentence_id=current_sentence_id,
                    sentence_type=SentenceType.FIRST,
                    content_type=ContentType.ACTION,
                )
            )

        # Set the maximum recursion depth to prevent an infinite loop; adjust as needed.
        MAX_DEPTH = 5
        force_final_answer = False  # Whether to force a final answer.

        if depth >= MAX_DEPTH:
            self.logger.bind(tag=TAG).debug(
                f"Maximum tool call depth reached {MAX_DEPTH}，Answers will be mandatory based on available information"
            )
            force_final_answer = True
            # Instruct the LLM to answer using the information already available.
            self.dialogue.put(
                Message(
                    role="user",
                    content="[System Hint] The maximum number of times a tool can be called has been reached, and please provide the final answer directly, based on all the information that is currently available. Don't try to call any more tools.。",
                )
            )

        # Define intent functions
        functions = None
        # At the maximum depth, disable tool calls and require the LLM to answer directly.
        if (
                self.intent_type == "function_call"
                and hasattr(self, "func_handler")
                and not force_final_answer
        ):
            functions = list(self.func_handler.get_functions())
            # Inject the direct_answer virtual tool only on the first call.
            # Do not inject it in recursive calls (depth > 0), or the model may call
            # direct_answer again while generating text and create a loop.
            if functions is not None and depth == 0:
                functions.append(DIRECT_ANSWER_TOOL)

        response_message = []

        try:
            # Use a dialogue with memory.
            memory_str = None
            # Query memory only when query is nonempty (indicating a user question).
            if self.memory is not None and query:
                future = asyncio.run_coroutine_threadsafe(
                    self.memory.query_memory(query), self.loop
                )
                memory_str = future.result()

            if self._turn_cancelled(current_sentence_id):
                return True

            # 仅在该说话人首次出现时把身份注入 system，之后靠对话历史首轮保留，
            # 避免每轮在 system 重复出现名字诱导模型反复称呼
            speaker_for_system = None
            # 展示名只取本轮数据（声纹快照 → query JSON），不读并发下会被覆盖的连接态
            cs = ""
            if speaker is not None:
                cs = (speaker.name or "").strip()
            if not cs and depth == 0 and query:
                q = query.strip()
                if q.startswith("{") and q.endswith("}"):
                    try:
                        parsed = json.loads(q)
                        if isinstance(parsed, dict):
                            cs = str(parsed.get("speaker") or "").strip()
                    except (json.JSONDecodeError, TypeError, ValueError):
                        pass
            if cs and cs != UNKNOWN_SPEAKER_NAME and cs not in self.system_introduced_speakers:
                self.system_introduced_speakers.add(cs)
                speaker_for_system = cs

            cancel_kwargs = (
                {"cancel_check": lambda: self._turn_cancelled(current_sentence_id)}
                if getattr(self.llm, "supports_cancel_check", False) else {}
            )
            if self.intent_type == "function_call" and functions is not None:
                # Use the streaming interface that supports functions.
                llm_responses = self.llm.response_with_functions(
                    self.session_id,
                    self.dialogue.get_llm_dialogue_with_memory(
                        memory_str, self.config.get("voiceprint", {}), speaker_for_system
                    ),
                    functions=functions,
                    **cancel_kwargs,
                )
            else:
                llm_responses = self.llm.response(
                    self.session_id,
                    self.dialogue.get_llm_dialogue_with_memory(
                        memory_str, self.config.get("voiceprint", {}), speaker_for_system
                    ),
                    **cancel_kwargs,
                )
        except Exception as e:
            if self._turn_cancelled(current_sentence_id):
                return True
            self.logger.bind(tag=TAG).error(f"LLM 处理出错 {query}: {e}")
            return None

        # Process the streaming response.
        tool_call_flag = False
        # Support multiple parallel tool calls by storing them in a list.
        tool_calls_list = []  # Format: [{"id": "", "name": "", "arguments": ""}].
        content_arguments = ""
        emotion_flag = True
        try:
            for response in llm_responses:
                if self._turn_cancelled(current_sentence_id):
                    break
                if self.intent_type == "function_call" and functions is not None:
                    content, tools_call = response
                    if "content" in response:
                        content = response["content"]
                        tools_call = None
                    if content is not None and len(content) > 0:
                        content_arguments += content

                    if not tool_call_flag and content_arguments.startswith("<tool_call>"):
                        # print("content_arguments", content_arguments)
                        tool_call_flag = True

                    if tools_call is not None and len(tools_call) > 0:
                        tool_call_flag = True
                        self._merge_tool_calls(tool_calls_list, tools_call)

                    # Extract direct_answer's response parameter as it streams and send it to TTS.
                    # Use a safe buffer to prevent JSON closing characters from leaking into TTS.
                    _DA_STREAM_BUFFER = 5
                    for tc in tool_calls_list:
                        if tc["name"] == "direct_answer" and tc.get("arguments"):
                            da_text = self._extract_direct_answer_response(tc["arguments"])
                            sent_len = tc.get("_da_sent", 0)
                            if da_text and len(da_text) > sent_len:
                                safe_end = max(sent_len, len(da_text) - _DA_STREAM_BUFFER)
                                if safe_end > sent_len:
                                    new_part = da_text[sent_len:safe_end]
                                    # Remove any JSON closing characters that may have leaked into the delta.
                                    new_part = self._clean_response_garbage(new_part)
                                    if new_part:
                                        tc["_da_sent"] = safe_end
                                        self.tts.tts_text_queue.put(
                                            TTSMessageDTO(
                                                sentence_id=current_sentence_id,
                                                sentence_type=SentenceType.MIDDLE,
                                                content_type=ContentType.TEXT,
                                                content_detail=new_part,
                                            )
                                        )
                else:
                    content = response

                # Get the emotion expression from the LLM response once, at the start of each dialogue turn.
                if emotion_flag and content is not None and content.strip():
                    if (self.features or {}).get("emoji", True):
                        asyncio.run_coroutine_threadsafe(
                            textUtils.get_emotion(self, content),
                            self.loop,
                        )
                    emotion_flag = False

                if content is not None and len(content) > 0:
                    if not tool_call_flag:
                        response_message.append(content)
                        self.tts.tts_text_queue.put(
                            TTSMessageDTO(
                                sentence_id=current_sentence_id,
                                sentence_type=SentenceType.MIDDLE,
                                content_type=ContentType.TEXT,
                                content_detail=content,
                            )
                        )
        except Exception as e:
            if self._turn_cancelled(current_sentence_id):
                return True
            self.logger.bind(tag=TAG).error(f"LLM stream processing error: {e}")
            self.tts.tts_text_queue.put(
                TTSMessageDTO(
                    sentence_id=current_sentence_id,
                    sentence_type=SentenceType.MIDDLE,
                    content_type=ContentType.TEXT,
                    content_detail=get_system_error_response(self.config),
                )
            )
            if depth == 0:
                self.tts.tts_text_queue.put(
                    TTSMessageDTO(
                        sentence_id=current_sentence_id,
                        sentence_type=SentenceType.LAST,
                        content_type=ContentType.ACTION,
                    )
                )
            return
        finally:
            close_stream = getattr(llm_responses, "close", None)
            if close_stream is not None:
                try:
                    close_stream()
                except Exception as e:
                    self.logger.bind(tag=TAG).debug(f"关闭 LLM 流失败: {e}")
            self.logger.bind(tag=TAG).debug(
                f"CHAT_STREAM_END turn={current_sentence_id} interrupted={self._turn_cancelled(current_sentence_id)}"
            )

        # 换轮即过期：不执行工具、不写历史；仅打断时跳过工具，partial 仍写入
        if current_sentence_id != self.sentence_id:
            return True

        # 处理function call
        if tool_call_flag and not self.client_abort:
            bHasError = False
            # Process the text-based tool-call format.
            if len(tool_calls_list) == 0 and content_arguments:
                a = extract_json_from_string(content_arguments)
                if a is not None:
                    try:
                        content_arguments_json = json.loads(a)
                        tool_calls_list.append(
                            {
                                "id": str(uuid.uuid4().hex),
                                "name": content_arguments_json["name"],
                                "arguments": json.dumps(
                                    content_arguments_json["arguments"],
                                    ensure_ascii=False,
                                ),
                            }
                        )
                    except Exception as e:
                        bHasError = True
                        response_message.append(a)
                else:
                    bHasError = True
                    response_message.append(content_arguments)
                if bHasError:
                    self.logger.bind(tag=TAG).error(
                        f"function call error: {content_arguments}"
                    )

            if not bHasError and len(tool_calls_list) > 0:
                # Process the direct_answer virtual tool.
                direct_answer_calls = [tc for tc in tool_calls_list if tc["name"] == "direct_answer"]
                real_tool_calls = [tc for tc in tool_calls_list if tc["name"] != "direct_answer"]

                if direct_answer_calls:
                    self.logger.bind(tag=TAG).debug(
                        f"Model selection direct_answer，Fluid has been broadcast, written in the history of dialogue"
                    )
                    for tc in direct_answer_calls:
                        da_response = self._extract_direct_answer_response(tc.get("arguments", "{}"))
                        if da_response:
                            # Flush the unsent portion of the streaming buffer.
                            sent_len = tc.get("_da_sent", 0)
                            remaining = da_response[sent_len:]
                            if remaining:
                                remaining = self._clean_response_garbage(remaining)
                                if remaining:
                                    self.tts.tts_text_queue.put(
                                        TTSMessageDTO(
                                            sentence_id=current_sentence_id,
                                            sentence_type=SentenceType.MIDDLE,
                                            content_type=ContentType.TEXT,
                                            content_detail=remaining,
                                        )
                                    )
                            # Add it to the dialogue history.
                            da_response = self._clean_response_garbage(da_response)
                            self.tts.store_tts_text(current_sentence_id, da_response)
                            self.dialogue.put(Message(role="assistant", content=da_response))

                    if not real_tool_calls:
                        if depth == 0:
                            self.tts.tts_text_queue.put(
                                TTSMessageDTO(
                                    sentence_id=current_sentence_id,
                                    sentence_type=SentenceType.LAST,
                                    content_type=ContentType.ACTION,
                                )
                            )
                        return

                    tool_calls_list = real_tool_calls

            if not bHasError and len(tool_calls_list) > 0:
                self.logger.bind(tag=TAG).debug(
                    f"Detected {len(tool_calls_list)} Tool Call"
                )

                # Text already spoken during the LLM streaming phase.
                streamed_text = ""
                if len(response_message) > 0:
                    streamed_text = "".join(response_message)
                    self.tts.store_tts_text(current_sentence_id, streamed_text)
                    self.dialogue.put(Message(role="assistant", content=streamed_text))
                response_message.clear()

                # Collect the futures for all tool calls.
                futures_with_data = []

                def cancel_pending_tools():
                    for f, _, _ in futures_with_data:
                        f.cancel()

                for tool_call_data in tool_calls_list:
                    if self._turn_cancelled(current_sentence_id):
                        # 已提交的 future 一并取消
                        cancel_pending_tools()
                        return True
                    self.logger.bind(tag=TAG).debug(
                        f"function_name={tool_call_data['name']}, function_id={tool_call_data['id']}, function_arguments={tool_call_data['arguments']}"
                    )

                    # Report the tool call using the shared method.
                    tool_input = json.loads(tool_call_data.get("arguments") or "{}")
                    enqueue_tool_report(self, tool_call_data['name'], tool_input)

                    async def invoke_tool(data=tool_call_data):
                        # 提交到事件循环后也可能已换轮，在真正执行前再次判断。
                        if self._turn_cancelled(current_sentence_id):
                            return None
                        return await self.func_handler.handle_llm_function_call(
                            self, data, speaker=speaker
                        )

                    future = asyncio.run_coroutine_threadsafe(invoke_tool(), self.loop)
                    futures_with_data.append((future, tool_call_data, tool_input))

                # Tool-call timeout is configurable and defaults to 30 seconds.
                tool_call_timeout = int(self.config.get("tool_call_timeout", 30))
                # Wait for the coroutines to finish (the slowest one determines the wait time).
                tool_results = []

                for future, tool_call_data, tool_input in futures_with_data:
                    try:
                        # 分段等待：完成即唤醒，等待期间响应取消，总预算 tool_call_timeout
                        deadline = time.time() + tool_call_timeout
                        while True:
                            try:
                                result = future.result(timeout=0.2)
                                break
                            except concurrent.futures.TimeoutError:
                                if self._turn_cancelled(current_sentence_id):
                                    cancel_pending_tools()
                                    return True
                                if time.time() >= deadline:
                                    raise
                        if self._turn_cancelled(current_sentence_id):
                            # 取消剩余未完成的 future
                            cancel_pending_tools()
                            return True
                        if result is None:
                            # 插件函数自身返回 None：不是取消，按错误处理，避免静默结束
                            self.logger.bind(tag=TAG).error(
                                f"工具 {tool_call_data['name']} 返回 None，按错误处理"
                            )
                            result = ActionResponse(
                                action=Action.ERROR,
                                result="工具没有返回结果，请稍后再试下！",
                            )
                        tool_results.append((result, tool_call_data))
                        # Report the tool-call result using the shared method.
                        enqueue_tool_report(self, tool_call_data['name'], tool_input, str(result.result) if result.result else None, report_tool_call=False)

                    except Exception as e:
                        self.logger.bind(tag=TAG).error(
                            f"Tool call timeout or anomaly: {tool_call_data['name']}, Error: {e}"
                        )
                        # Return an error on timeout so the entire flow does not hang.
                        tool_results.append((
                            ActionResponse(action=Action.ERROR, result="Oh, there's something wrong with the network. Please try again later.！"),
                            tool_call_data
                        ))
                        # Report the tool-call error.
                        enqueue_tool_report(self, tool_call_data['name'], tool_input, str(e), report_tool_call=False)

                # 统一处理工具调用结果
                if self._turn_cancelled(current_sentence_id):
                    return True
                if tool_results:
                    self._handle_function_result(
                        tool_results, depth=depth, streamed_text=streamed_text,
                        speaker=speaker, current_sentence_id=current_sentence_id,
                    )

        # 换轮后不得写入，打断时仍写入 partial
        if current_sentence_id != self.sentence_id:
            return True
        if len(response_message) > 0:
            text_buff = "".join(response_message)
            self.tts.store_tts_text(current_sentence_id, text_buff)
            self.dialogue.put(Message(role="assistant", content=text_buff))

        # 打断后 stop 已直发，无需收尾
        if depth == 0 and not self.client_abort:
            self.tts.tts_text_queue.put(
                TTSMessageDTO(
                    sentence_id=current_sentence_id,
                    sentence_type=SentenceType.LAST,
                    content_type=ContentType.ACTION,
                )
            )
            # Defer the calculation with a lambda so get_llm_dialogue() runs only at DEBUG level.
            self.logger.bind(tag=TAG).debug(
                lambda: json.dumps(
                    self.dialogue.get_llm_dialogue(), indent=4, ensure_ascii=False
                )
            )

        return True

    def _handle_function_result(self, tool_results, depth, streamed_text="", speaker=None, current_sentence_id=None):
        current_sentence_id = current_sentence_id or self.sentence_id

        if self._turn_cancelled(current_sentence_id):
            return
        need_llm_tools = []
        record_tools = []

        for result, tool_call_data in tool_results:
            if self._turn_cancelled(current_sentence_id):
                return
            if result.action in [
                Action.RESPONSE,
                Action.NOTFOUND,
                Action.ERROR,
            ]:
                text = result.response if result.response else result.result
                if streamed_text and text in streamed_text:
                    self.logger.bind(tag=TAG).debug(
                        f"Skipping duplicate TTS for tool {tool_call_data['name']}, already streamed"
                    )
                else:
                    self.tts.tts_one_sentence(self, ContentType.TEXT, content_detail=text, sentence_id=current_sentence_id)
                    self.tts.store_tts_text(current_sentence_id, text)
                self.dialogue.put(Message(role="assistant", content=text))
            elif result.action == Action.REQLLM:
                need_llm_tools.append((result, tool_call_data))
            elif result.action == Action.RECORD:
                record_tools.append((result, tool_call_data))
            else:
                pass

        # Action.RECORD：写入完整工具调用链（assistant(tool_calls) → tool(result) → assistant(response)）
        if self._turn_cancelled(current_sentence_id):
            return
        # 模型从历史中学到工具调用模式，不额外调用LLM
        if record_tools:
            # Build an assistant message with tool_calls to record which tools the model called.
            all_tool_calls = [
                {
                    "id": tool_call_data["id"],
                    "function": {
                        "arguments": (
                            "{}"
                            if tool_call_data["arguments"] == ""
                            else tool_call_data["arguments"]
                        ),
                        "name": tool_call_data["name"],
                    },
                    "type": "function",
                    "index": idx,
                }
                for idx, (_, tool_call_data) in enumerate(record_tools)
            ]
            self.dialogue.put(Message(role="assistant", tool_calls=all_tool_calls))

            # Add each tool's execution result to record what it returned.
            for result, tool_call_data in record_tools:
                text = result.result or ""
                self.dialogue.put(
                    Message(
                        role="tool",
                        tool_call_id=(
                            str(uuid.uuid4())
                            if tool_call_data["id"] is None
                            else tool_call_data["id"]
                        ),
                        content=text,
                    )
                )

            # Use fixed text as the final response to complete the standard three-part
            # sequence, ensuring the next message is from the user rather than another tool.
            response_parts = []
            for result, _ in record_tools:
                resp = result.response or result.result
                if resp:
                    response_parts.append(resp)
            if response_parts:
                self.dialogue.put(Message(role="assistant", content="，".join(response_parts)))

        if need_llm_tools:
            all_tool_calls = [
                {
                    "id": tool_call_data["id"],
                    "function": {
                        "arguments": (
                            "{}"
                            if tool_call_data["arguments"] == ""
                            else tool_call_data["arguments"]
                        ),
                        "name": tool_call_data["name"],
                    },
                    "type": "function",
                    "index": idx,
                }
                for idx, (_, tool_call_data) in enumerate(need_llm_tools)
            ]
            self.dialogue.put(Message(role="assistant", tool_calls=all_tool_calls))

            for result, tool_call_data in need_llm_tools:
                text = result.result
                if text is not None and len(text) > 0:
                    self.dialogue.put(
                        Message(
                            role="tool",
                            tool_call_id=(
                                str(uuid.uuid4())
                                if tool_call_data["id"] is None
                                else tool_call_data["id"]
                            ),
                            content=text,
                        )
                    )

            self.chat(
                None, depth=depth + 1, speaker=speaker,
                current_sentence_id=current_sentence_id,
            )

    def _report_worker(self):
        """Chat-history reporting worker thread."""
        while not self.stop_event.is_set():
            try:
                # Get data from the queue with a timeout to periodically check the stop event.
                item = self.report_queue.get(timeout=1)
                if item is None:  # 检测毒丸对象
                    self.report_queue.task_done()
                    break
                try:
                    # 已在专用上报线程内，避免慢请求和重试占用聊天线程池。
                    if not self.stop_event.is_set():
                        self._process_report(*item)
                except Exception as e:
                    self.logger.bind(tag=TAG).error(f"聊天记录上报线程异常: {e}")
                finally:
                    self.report_queue.task_done()
            except queue.Empty:
                continue
            except Exception as e:
                self.logger.bind(tag=TAG).error(f"Chat records reporting unusual work lines: {e}")

        self.logger.bind(tag=TAG).info("Chat log reporting quit")

    def _process_report(self, type, text, audio_data, report_time):
        """Process a reporting task."""
        try:
            # Run asynchronous reporting in the event loop.
            asyncio.run(report(self, type, text, audio_data, report_time))
        except Exception as e:
            self.logger.bind(tag=TAG).error(f"上报处理异常: {e}")

    def clearSpeakStatus(self):
        self.client_is_speaking = False
        self.logger.bind(tag=TAG).debug(f"Clear Service Speech State")

    async def close(self, ws=None):
        """Clean up resources."""
        try:
            # Clean up VAD connection resources.
            if (
                    hasattr(self, "vad")
                    and self.vad
                    and hasattr(self.vad, "release_conn_resources")
            ):
                self.vad.release_conn_resources(self)

            # Clean up the Opus decoder.
            if hasattr(self, "_connection_opus_decoder"):
                try:
                    delattr(self, "_connection_opus_decoder")
                except Exception:
                    pass

            # Clean up the audio buffer.
            if hasattr(self, "audio_buffer"):
                self.audio_buffer.clear()

            # Cancel the timeout task.
            if self.timeout_task and not self.timeout_task.done():
                self.timeout_task.cancel()
                try:
                    await self.timeout_task
                except asyncio.CancelledError:
                    pass
                self.timeout_task = None

            # Cancel the AEC cache cleanup task.
            if hasattr(self, "_aec_cache_cleanup_task") and self._aec_cache_cleanup_task and not self._aec_cache_cleanup_task.done():
                self._aec_cache_cleanup_task.cancel()
                try:
                    await self._aec_cache_cleanup_task
                except asyncio.CancelledError:
                    pass
                self._aec_cache_cleanup_task = None

            # Clean up the AEC cache.
            if hasattr(self, "aec_audio_cache"):
                self.aec_audio_cache.clear()
                self.aec_audio_cache_time.clear()

            # Clean up the tool-handler resources.
            if hasattr(self, "func_handler") and self.func_handler:
                try:
                    await self.func_handler.cleanup()
                except Exception as cleanup_error:
                    self.logger.bind(tag=TAG).error(
                        f"Error cleaning tool processor: {cleanup_error}"
                    )

            # Trigger the stop event.
            if self.stop_event:
                self.stop_event.set()

            # 清空任务队列
            self.clear_queues(include_reports=True)

            # Close the WebSocket connection.
            try:
                if ws:
                    # Check the WebSocket state safely before closing it.
                    try:
                        if hasattr(ws, "closed") and not ws.closed:
                            await ws.close()
                        elif hasattr(ws, "state") and ws.state.name != "CLOSED":
                            await ws.close()
                        else:
                            # If there is no closed attribute, try to close it directly.
                            await ws.close()
                    except Exception:
                        # Ignore errors if closing fails.
                        pass
                elif self.websocket:
                    try:
                        if (
                                hasattr(self.websocket, "closed")
                                and not self.websocket.closed
                        ):
                            await self.websocket.close()
                        elif (
                                hasattr(self.websocket, "state")
                                and self.websocket.state.name != "CLOSED"
                        ):
                            await self.websocket.close()
                        else:
                            # If there is no closed attribute, try to close it directly.
                            await self.websocket.close()
                    except Exception:
                        # Ignore errors if closing fails.
                        pass
            except Exception as ws_error:
                self.logger.bind(tag=TAG).error(f"CloseWebSocketError while connecting: {ws_error}")

            if self.tts:
                await self.tts.close()
            if self.asr:
                await self.asr.close()

            # Shut down the thread pool last to avoid blocking.
            if self.executor:
                try:
                    self.executor.shutdown(wait=False)
                except Exception as executor_error:
                    self.logger.bind(tag=TAG).error(
                        f"Error closing thread pool: {executor_error}"
                    )
                self.executor = None
            self.logger.bind(tag=TAG).info("Connection resource released")
        except Exception as e:
            self.logger.bind(tag=TAG).error(f"Error closing connection: {e}")
        finally:
            # Ensure that the stop event is set.
            if self.stop_event:
                self.stop_event.set()

    def clear_queues(self, *, include_reports=False):
        """打断只清理播放队列；断开连接时才丢弃待上报记录。"""
        if include_reports:
            while True:
                try:
                    self.report_queue.get_nowait()
                except queue.Empty:
                    break
                self.report_queue.task_done()
        if self.tts:
            self.logger.bind(tag=TAG).debug(
                f"Start cleaning up.: TTSQueue Size={self.tts.tts_text_queue.qsize()}, Audio Queue Size={self.tts.tts_audio_queue.qsize()}"
            )

            # Clear the queue without blocking.
            for q in [
                self.tts.tts_text_queue,
                self.tts.tts_audio_queue,
            ]:
                if not q:
                    continue
                while True:
                    try:
                        q.get_nowait()
                    except queue.Empty:
                        break

            # Reset the audio flow controller by canceling background tasks and clearing the queue.
            if hasattr(self, "audio_rate_controller") and self.audio_rate_controller:
                self.audio_rate_controller.reset()
                self.logger.bind(tag=TAG).debug("Reset Audio Stream controller")

            self.logger.bind(tag=TAG).debug(
                f"Liquidation: TTSQueue Size={self.tts.tts_text_queue.qsize()}, Audio Queue Size={self.tts.tts_audio_queue.qsize()}"
            )

    def reset_audio_states(self):
        """
        Reset all audio-related states(VAD + ASR)
        """
        # Reset VAD states
        self.client_audio_buffer.clear()
        self.client_have_voice = False
        self.client_voice_stop = False
        self.client_voice_window.clear()
        self.last_is_voice = False
        self.vad_last_voice_time = 0.0

        # Clear ASR buffers
        self.asr_audio.clear()

        self.logger.bind(tag=TAG).debug("All audio states reset.")

    def chat_and_close(self, text):
        """Chat with the user and then close the connection"""
        try:
            # Use the existing chat method
            self.chat(text)

            # After chat is complete, close the connection
            self.close_after_chat = True
        except Exception as e:
            self.logger.bind(tag=TAG).error(f"Chat and close error: {str(e)}")

    async def _check_timeout(self):
        """Check for a connection timeout."""
        try:
            while not self.stop_event.is_set():
                last_activity_time = self.last_activity_time
                if self.need_bind:
                    last_activity_time = self.first_activity_time

                # Check for a timeout only if the timestamp has been initialized.
                if last_activity_time > 0.0:
                    current_time = time.time() * 1000
                    if current_time - last_activity_time > self.timeout_seconds * 1000:
                        if not self.stop_event.is_set():
                            self.logger.bind(tag=TAG).info("Connection timed out, ready to close.")
                            # Set the stop event to prevent duplicate processing.
                            self.stop_event.set()
                            # Wrap the close operation in try/except so an exception cannot block execution.
                            try:
                                await self.close(self.websocket)
                            except Exception as close_error:
                                self.logger.bind(tag=TAG).error(
                                    f"Error closing connection over time: {close_error}"
                                )
                        break
                # Check every 10 seconds to avoid checking too frequently.
                await asyncio.sleep(10)
        except Exception as e:
            self.logger.bind(tag=TAG).error(f"Overtime check job error: {e}")
        finally:
            self.logger.bind(tag=TAG).info("Timeout check quit")

    async def _check_aec_cache_expiry(self):
        """Periodically clean up expired AEC cache entries."""
        try:
            while not self.stop_event.is_set():
                if hasattr(self, "aec_audio_cache") and self.aec_audio_cache:
                    current_time = time.time()
                    expired_keys = [
                        ts for ts, cache_time in list(self.aec_audio_cache_time.items())
                        if current_time - cache_time > 120  # Expire after 2 minutes.
                    ]
                    for ts in expired_keys:
                        self.aec_audio_cache.pop(ts, None)
                        self.aec_audio_cache_time.pop(ts, None)
                    if expired_keys:
                        self.logger.bind(tag=TAG).debug(f"[AEC] Clear Expired Cache {len(expired_keys)} Article")
                # Check every 30 seconds.
                await asyncio.sleep(30)
        except Exception as e:
            self.logger.bind(tag=TAG).error(f"AECCache cleanup task error: {e}")

    @staticmethod
    def _extract_direct_answer_response(arguments_str):
        """Extract the response value from direct_answer's arguments.
        Use Priority json.loads Standard resolution, flow phase fallback To String Extract。
        """
        if not arguments_str:
            return ""
        # Try standard JSON parsing first (for complete, well-formed JSON).
        try:
            data = json.loads(arguments_str)
            if isinstance(data, dict) and "response" in data:
                return data["response"]
        except (json.JSONDecodeError, TypeError):
            pass
        # Fallback: JSON may be incomplete during streaming, so extract it from the string.
        marker = '"response": "'
        idx = arguments_str.find(marker)
        if idx < 0:
            marker = '"response":"'
            idx = arguments_str.find(marker)
        if idx < 0:
            return ""
        start = idx + len(marker)
        raw = arguments_str[start:]
        # Remove trailing JSON closing characters if the JSON is complete.
        if raw.endswith('"}'):
            raw = raw[:-2]
        elif raw.endswith('"'):
            raw = raw[:-1]
        # Handle JSON escaping.
        raw = raw.replace('\\"', '"').replace('\\n', '\n').replace('\\\\', '\\')
        return raw

    @staticmethod
    def _clean_response_garbage(text):
        """Remove any JSON closing characters that may have leaked into the response.
        Models sometimes. response Generate in content JSON Closed Characters (e. g. ）"}} or '})，
        These are not part of the story. They need to be removed.。
        """
        if not text:
            return text
        # Remove stray JSON closing characters on a line by themselves (for example,
        # extra braces or quotation marks).
        _garbage_chars = frozenset('")\'}）')
        lines = text.split('\n')
        cleaned = []
        for line in lines:
            stripped = line.strip()
            if stripped and len(stripped) <= 8 and all(c in _garbage_chars for c in stripped):
                continue
            cleaned.append(line)
        result = '\n'.join(cleaned)
        # Remove any remaining JSON closing characters at the end.
        result = re.sub(r'["\'}\]]+$', '', result.rstrip()).rstrip()
        return result

    def _merge_tool_calls(self, tool_calls_list, tools_call):
        """Merge tool-call lists.

        Args:
            tool_calls_list: Tool calls collected so far.
            tools_call: New tool call.
        """
        for tool_call in tools_call:
            tool_index = getattr(tool_call, "index", None)
            if tool_index is None:
                if tool_call.function.name:
                    # A function_name indicates a new tool call.
                    tool_index = len(tool_calls_list)
                else:
                    tool_index = len(tool_calls_list) - 1 if tool_calls_list else 0

            # Ensure the list has enough entries.
            if tool_index >= len(tool_calls_list):
                tool_calls_list.append({"id": "", "name": "", "arguments": ""})

            # Update the tool-call information.
            if tool_call.id:
                tool_calls_list[tool_index]["id"] = tool_call.id
            if tool_call.function.name:
                tool_calls_list[tool_index]["name"] = tool_call.function.name
            if tool_call.function.arguments:
                tool_calls_list[tool_index]["arguments"] += tool_call.function.arguments
