import os
import uuid
import json
import time
import queue
import asyncio
import traceback
import websockets

from config.logger import setup_logging
from core.utils.tts import MarkdownCleaner
from core.utils.alibl_endpoint import build_ws_connect_options, resolve_ws_url
from core.providers.tts.base import TTSProviderBase
from core.providers.tts.dto.dto import SentenceType, ContentType, InterfaceType

TAG = __name__
logger = setup_logging()


class TTSProvider(TTSProviderBase):
    TTS_PARAM_CONFIG = [
        ("ttsVolume", "volume", 0, 100, 50, int),
        ("ttsRate", "rate", 0.5, 2.0, 1.0, lambda v: round(v, 1)),
        ("ttsPitch", "pitch", 0.5, 2.0, 1.0, lambda v: round(v, 1)),
    ]

    def __init__(self, config, delete_audio_file):
        super().__init__(config, delete_audio_file)

        self.interface_type = InterfaceType.DUAL_STREAM
        # Base configuration.
        self.api_key = config.get("api_key")
        if not self.api_key:
            raise ValueError("api_key is required for CosyVoice TTS")

        # WebSocket configuration.
        self.ws_url = resolve_ws_url(config.get("ws_url"))
        self.ws_connect_options = build_ws_connect_options(self.tts_timeout)
        self.ws = None
        self._monitor_task = None
        self.activate_session = False
        self.last_active_time = None

        # Model and voice configuration.
        self.model = config.get("model", "cosyvoice-v2")
        self.voice = config.get("voice", "longxiaochun_v2")  # Default Sound
        if config.get("private_voice"):
            self.voice = config.get("private_voice")

        # Audio parameter configuration.
        self.format = config.get("format", "pcm")

        volume = config.get("volume", "50")
        self.volume = int(volume) if volume else 50

        rate = config.get("rate", "1.0")
        self.rate = float(rate) if rate else 1.0

        pitch = config.get("pitch", "1.0")
        self.pitch = float(pitch) if pitch else 1.0

        # Apply percentage adjustments if present; otherwise, use the public configuration.
        self._apply_percentage_params(config)

        self.header = {
            "Authorization": f"Bearer {self.api_key}",
            # "user-agent": "your_platform_info", // Optional.
            # "X-DashScope-WorkSpace": workspace, // Optional; Alibaba Cloud Bailian workspace ID.
            "X-DashScope-DataInspection": "enable",
        }

    async def _ensure_connection(self):
        """EnsureWebSocketConnection is available, support60Reuse connections in seconds"""
        try:
            current_time = time.time()
            if (
                self.ws
                and self.ws.close_code is None
                and current_time - self.last_active_time < 60
            ):
                # Reuse the connection for consecutive conversations only within one minute.
                logger.bind(tag=TAG).debug(f"Use existing links...")
                return self.ws
            logger.bind(tag=TAG).debug("Start New Connection...")

            # Cancel the old listener task before establishing a new connection.
            await self._cancel_monitor_task()

            self.ws = await websockets.connect(
                self.ws_url,
                additional_headers=self.header,
                ping_interval=30,
                ping_timeout=10,
                close_timeout=10,
                **self.ws_connect_options,
            )

            logger.bind(tag=TAG).debug("WebSocketConnection established successfully")
            self.last_active_time = current_time
            return self.ws
        except Exception as e:
            logger.bind(tag=TAG).error(f"Failed to create connection: {str(e)}")
            self.ws = None
            self.last_active_time = None
            raise

    def tts_text_priority_thread(self):
        """FluidTTSText Processing Liner"""
        while not self.conn.stop_event.is_set():
            try:
                message = self.tts_text_queue.get(timeout=1)

                if self.conn.client_abort:
                    try:
                        logger.bind(tag=TAG).info("Interrupted message received. Over.TTSText Processing Liner")
                        if self.activate_session:
                            # 结束当前活跃会话（session_turn）
                            asyncio.run_coroutine_threadsafe(
                                self.finish_session(getattr(self, "session_turn", None)),
                                loop=self.conn.loop,
                            )
                        continue
                    except Exception as e:
                        logger.bind(tag=TAG).error(f"CancelTTSSession failed: {str(e)}")
                        continue

                # Filter stale messages by checking whether sentence_id matches.
                if message.sentence_id != self.conn.sentence_id:
                    continue

                # 记录来源轮次，回调按此打标签
                self.current_sentence_id = message.sentence_id

                logger.bind(tag=TAG).debug(
                    f"Copy that.TTSTasks｜{message.sentence_type.name} ｜ {message.content_type.name} | SessionID: {message.sentence_id}"
                )

                if message.sentence_type == SentenceType.FIRST:
                    # 重置流式处理状态
                    # 初始化会话
                    try:
                        if not getattr(self.conn, "sentence_id", None):
                            self.conn.sentence_id = uuid.uuid4().hex
                            logger.bind(tag=TAG).debug(f"Automatically generate new SessionID: {self.conn.sentence_id}")

                        # Establish the connection now; start the session when text arrives.
                        logger.bind(tag=TAG).debug("Ready.TTSConnect (session not opened for now)）...")
                        if self.activate_session:
                            future = asyncio.run_coroutine_threadsafe(
                                self.close(),
                                loop=self.conn.loop,
                            )
                            future.result(timeout=self.tts_timeout)
                        # 旧监听任务已停，再复位共享编码器
                        self.reset_stream_state()
                        future = asyncio.run_coroutine_threadsafe(
                            self._ensure_connection(),
                            loop=self.conn.loop,
                        )
                        future.result(timeout=self.tts_timeout)
                        self.before_stop_play_files.clear()
                        logger.bind(tag=TAG).debug("TTSConnection ready.")
                    except Exception as e:
                        logger.bind(tag=TAG).error(f"Ready.TTSConnection failed: {str(e)}")

                elif ContentType.TEXT == message.content_type:
                    if message.content_detail:
                        try:
                            logger.bind(tag=TAG).debug(
                                f"Start SendingTTSText: {message.content_detail}"
                            )
                            future = asyncio.run_coroutine_threadsafe(
                                self.text_to_speak(message.content_detail, None, message.sentence_id),
                                loop=self.conn.loop,
                            )
                            future.result(timeout=self.tts_timeout)
                        except Exception as e:
                            logger.bind(tag=TAG).error(f"SendTTSText Failed: {str(e)}")
                            continue

                elif ContentType.FILE == message.content_type:
                    logger.bind(tag=TAG).info(
                        f"Add audio file to playlist: {message.content_file}"
                    )
                    if message.content_file and os.path.exists(message.content_file):
                        # Process file audio data first.
                        self._process_audio_file_stream(message.content_file, callback=lambda audio_data: self.handle_audio_file(audio_data, message.content_detail))

                if message.sentence_type == SentenceType.LAST:
                    try:
                        logger.bind(tag=TAG).debug("Start EndTTSSession...")
                        # Flush any remaining replacement text from the sliding window at the end of the sentence.
                        if self._pending_prefix:
                            future = asyncio.run_coroutine_threadsafe(
                                self.text_to_speak(self._pending_prefix, None, message.sentence_id),
                                loop=self.conn.loop,
                            )
                            future.result(timeout=self.tts_timeout)
                        if not self.activate_session:
                            # 本轮无文本，未开启会话，直接收尾
                            self._process_before_stop_play_files(message.sentence_id)
                            continue
                        future = asyncio.run_coroutine_threadsafe(
                            self.finish_session(message.sentence_id),
                            loop=self.conn.loop,
                        )
                        future.result()
                    except Exception as e:
                        logger.bind(tag=TAG).error(f"EndTTSSession failed: {str(e)}")
                        continue

            except queue.Empty:
                continue
            except Exception as e:
                logger.bind(tag=TAG).error(
                    f"ProcessTTSText Failed: {str(e)}, Type: {type(e).__name__}, Stack: {traceback.format_exc()}"
                )
                continue

    async def text_to_speak(self, text, _, sentence_id=None):
        """发送文本到TTS服务进行合成。sentence_id: 本段文本所属轮次。"""
        try:
            # Filter Markdown.
            filtered_text = MarkdownCleaner.clean_markdown(text)

            if filtered_text:
                # Use sliding-window matching to handle replacement terms split across chunks.
                confirmed_texts, self._pending_prefix = self._match_stream_text(filtered_text)
                confirmed_texts = [txt for txt in confirmed_texts if txt]
                if not confirmed_texts:
                    return

                # 会话归属本次文本的轮次
                turn_id = sentence_id or getattr(self, "session_turn", None) or self.conn.sentence_id

                # 有文本时才开启会话
                if not self.activate_session:
                    await self.start_session(turn_id)

                # 提交与执行之间可能已打断/换轮
                if sentence_id is not None and not self.is_turn_active(sentence_id):
                    return

                # Send each confirmed text segment.
                for txt in confirmed_texts:
                    if self.ws:
                        continue_task_message = {
                            "header": {
                                "action": "continue-task",
                                "task_id": turn_id,
                                "streaming": "duplex",
                            },
                            "payload": {"input": {"text": txt}},
                        }
                        await self.ws.send(json.dumps(continue_task_message))
                        self.last_active_time = time.time()
            return
        except Exception as e:
            logger.bind(tag=TAG).error(f"SendTTSText Failed: {str(e)}")
            if self.ws:
                try:
                    await self.ws.close()
                except:
                    pass
                self.ws = None
            raise

    async def start_session(self, session_id):
        """StartTTSSession"""
        logger.bind(tag=TAG).debug(f"Start Session～～{session_id}")
        try:
            # 本会话绑定启动时的轮次
            self.session_turn = session_id
            # 上个会话处于激活状态时关闭上个连接新建链接
            if self.activate_session:
                await self.close()

            # Ensure the connection is available.
            await self._ensure_connection()

            # Start the listener task.
            if self._monitor_task is None or self._monitor_task.done():
                logger.bind(tag=TAG).debug("Start listening mission...")
                self._monitor_task = asyncio.create_task(self._start_monitor_tts_response())

            # Mark the session active only after the connection is ready, so that the old
            # listener task cannot reset the flag while exiting.
            self.activate_session = True

            # Send a run-task message to start the session.
            run_task_message = {
                "header": {
                    "action": "run-task",
                    "task_id": session_id,
                    "streaming": "duplex",
                },
                "payload": {
                    "task_group": "audio",
                    "task": "tts",
                    "function": "SpeechSynthesizer",
                    "model": self.model,
                    "parameters": {
                        "text_type": "PlainText",
                        "voice": self.voice,
                        "format": self.format,
                        "sample_rate": self.conn.sample_rate,
                        "volume": self.volume,
                        "rate": self.rate,
                        "pitch": self.pitch,
                    },
                    "input": {}
                },
            }

            await self.ws.send(json.dumps(run_task_message))
            self.last_active_time = time.time()
            logger.bind(tag=TAG).debug("Session Start request sent")
        except Exception as e:
            logger.bind(tag=TAG).error(f"Failed to start session: {str(e)}")
            await self.close()
            raise

    async def finish_session(self, session_id):
        """EndTTSSession"""
        logger.bind(tag=TAG).debug(f"Close Session～～{session_id}")
        try:
            if self.ws and session_id:
                # Send a finish-task message.
                finish_task_message = {
                    "header": {
                        "action": "finish-task",
                        "task_id": session_id,
                        "streaming": "duplex",
                    },
                    "payload": {
                        "input": {}
                    }
                }

                await self.ws.send(json.dumps(finish_task_message))
                self.last_active_time = time.time()

        except Exception as e:
            logger.bind(tag=TAG).error(f"Closing Session Failed: {str(e)}")
            await self.close()
            raise

    async def close(self):
        """Clearing resources"""
        await super().close()
        self.activate_session = False
        await self._cancel_monitor_task()

        # Close the WebSocket connection.
        if self.ws:
            try:
                await self.ws.close()
            except:
                pass
            self.ws = None
            self.last_active_time = None

    async def _cancel_monitor_task(self):
        """Cancel listening assignments"""
        if self._monitor_task and not self._monitor_task.done():
            self._monitor_task.cancel()
            try:
                await self._monitor_task
            except asyncio.CancelledError:
                pass
            except Exception as e:
                logger.bind(tag=TAG).warning(f"Uninterviewed task error: {e}")
        self._monitor_task = None

    async def _start_monitor_tts_response(self):
        """监听TTS响应 - 长期运行"""
        self.ensure_encoder()
        try:
            while not self.conn.stop_event.is_set():
                try:
                    msg = await self.ws.recv()
                    self.last_active_time = time.time()

                    if isinstance(msg, str):  # JSONControl Message
                        try:
                            data = json.loads(msg)
                            header = data.get("header", {})
                            event = header.get("event")
                            task_id = header.get("task_id")

                            # Handle responses only for the active session.
                            if task_id and self.conn.sentence_id != task_id:
                                continue

                            turn_id = task_id or getattr(self, "session_turn", None)
                            handler = self.opus_handler_for_sentence(turn_id)

                            if event == "task-started":
                                logger.bind(tag=TAG).debug("TTSMission started successfully~")
                            elif event == "result-generated":
                                output = data.get("payload", {}).get("output", {})
                                if output.get("type") == "sentence-begin":
                                    original_text = output.get("original_text")
                                    self.tts_text = self._restore_original_text(original_text)
                                    logger.bind(tag=TAG).debug(f"句子语音生成开始: {self.tts_text}")
                                    self.tts_audio_queue.put(
                                        (SentenceType.FIRST, [], self.tts_text, turn_id)
                                    )
                                elif output.get("type") == "sentence-end":
                                    logger.bind(tag=TAG).info(f"Sentence speech generation succeeded： {self.tts_text}")
                            elif event == "task-finished":
                                logger.bind(tag=TAG).debug("TTSMission accomplished.~")
                                self.activate_session = False
                                # 任务完成，flush编码器残帧，避免句尾丢帧
                                self.opus_encoder.encode_pcm_to_opus_stream(b"", True, callback=handler)
                                self._process_before_stop_play_files(turn_id)
                            elif event == "task-failed":
                                error_code = header.get("error_code", "unknown")
                                error_message = header.get("error_message", "Unknown error")
                                logger.bind(tag=TAG).error(
                                    f"TTSMission Failed: {error_code} - {error_message}"
                                )
                                self.activate_session = False
                                break
                        except json.JSONDecodeError:
                            logger.bind(tag=TAG).warning("Received invalidJSONMessage")
                    elif isinstance(msg, (bytes, bytearray)):
                        self.opus_encoder.encode_pcm_to_opus_stream(
                            msg, False,
                            callback=self.opus_handler_for_sentence(
                                getattr(self, "session_turn", None)
                            ),
                        )
                except websockets.ConnectionClosed:
                    logger.bind(tag=TAG).warning("WebSocketConnection closed")
                    break
                except Exception as e:
                    logger.bind(tag=TAG).error(
                        f"ProcessTTSError responding: {e}\n{traceback.format_exc()}"
                    )
                    break

        # Close the connection and clear references when the listener task exits.
        finally:
            if self.ws:
                try:
                    await self.ws.close()
                except:
                    pass
                self.ws = None
            self._monitor_task = None

    def to_tts(self, text: str) -> list:
        """非流式生成音频数据，用于生成音频及测试场景"""
        self.ensure_encoder()
        # 临时编码器，不与 monitor 共享
        enc = self._new_encoder()
        try:
            # Create an event loop.
            loop = asyncio.new_event_loop()
            asyncio.set_event_loop(loop)

            # Generate a session ID.
            session_id = uuid.uuid4().hex
            # Store the audio data.
            audio_data = []

            async def _generate_audio():
                ws = await websockets.connect(
                    self.ws_url,
                    additional_headers=self.header,
                    ping_interval=30,
                    ping_timeout=10,
                    close_timeout=10,
                    max_size=10 * 1024 * 1024,
                    **self.ws_connect_options,
                )

                try:
                    # Send a run-task message to start the session.
                    run_task_message = {
                        "header": {
                            "action": "run-task",
                            "task_id": session_id,
                            "streaming": "duplex",
                        },
                        "payload": {
                            "task_group": "audio",
                            "task": "tts",
                            "function": "SpeechSynthesizer",
                            "model": self.model,
                            "parameters": {
                                "text_type": "PlainText",
                                "voice": self.voice,
                                "format": self.format,
                                "sample_rate": self.conn.sample_rate,
                                "volume": self.volume,
                                "rate": self.rate,
                                "pitch": self.pitch,
                            },
                            "input": {}
                        },
                    }
                    await ws.send(json.dumps(run_task_message))

                    # Wait for the task to start.
                    task_started = False
                    while not task_started:
                        msg = await ws.recv()
                        if isinstance(msg, str):
                            data = json.loads(msg)
                            header = data.get("header", {})
                            if header.get("event") == "task-started":
                                task_started = True
                                logger.bind(tag=TAG).debug("TTSTask started.")
                            elif header.get("event") == "task-failed":
                                error_code = header.get("error_code", "unknown")
                                error_message = header.get("error_message", "Unknown error")
                                raise Exception(
                                    f"Failed to start task: {error_code} - {error_message}"
                                )

                    # Send the text.
                    filtered_text = MarkdownCleaner.clean_markdown(text)
                    if self._correct_words_pattern:
                        filtered_text = self._correct_words_pattern.sub(lambda m: self.correct_words[m.group(0)], filtered_text)
                    # Send a continue-task message.
                    continue_task_message = {
                        "header": {
                            "action": "continue-task",
                            "task_id": session_id,
                            "streaming": "duplex",
                        },
                        "payload": {"input": {"text": filtered_text}},
                    }
                    await ws.send(json.dumps(continue_task_message))

                    # Send a finish-task message.
                    finish_task_message = {
                        "header": {
                            "action": "finish-task",
                            "task_id": session_id,
                            "streaming": "duplex",
                        },
                        "payload": {
                            "input": {}
                        }
                    }
                    await ws.send(json.dumps(finish_task_message))

                    # Receive audio data.
                    task_finished = False
                    while not task_finished:
                        msg = await ws.recv()
                        if isinstance(msg, (bytes, bytearray)):
                            enc.encode_pcm_to_opus_stream(
                                msg,
                                end_of_stream=False,
                                callback=lambda opus: audio_data.append(opus)
                            )
                        elif isinstance(msg, str):
                            data = json.loads(msg)
                            header = data.get("header", {})
                            if header.get("event") == "task-finished":
                                task_finished = True
                                # 任务完成，flush编码器残帧，避免句尾丢帧
                                enc.encode_pcm_to_opus_stream(
                                    b"",
                                    end_of_stream=True,
                                    callback=lambda opus: audio_data.append(opus)
                                )
                                logger.bind(tag=TAG).debug("TTS任务完成")
                            elif header.get("event") == "task-failed":
                                error_code = header.get("error_code", "unknown")
                                error_message = header.get("error_message", "Unknown error")
                                raise Exception(
                                    f"Synth Failed: {error_code} - {error_message}"
                                )

                finally:
                    # Clean up resources.
                    try:
                        await ws.close()
                    except:
                        pass

            # Run the asynchronous task.
            loop.run_until_complete(_generate_audio())
            loop.close()

            return audio_data

        except Exception as e:
            logger.bind(tag=TAG).error(f"Failed to generate audio data: {str(e)}")
            return []
