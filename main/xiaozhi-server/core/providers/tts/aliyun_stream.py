import os
import uuid
import json
import hmac
import hashlib
import base64
import time
import queue
import asyncio
import traceback
import websockets

from asyncio import Task
from urllib import parse
from datetime import datetime
from config.logger import setup_logging
from core.utils.tts import MarkdownCleaner
from core.providers.tts.base import TTSProviderBase
from core.providers.tts.dto.dto import SentenceType, ContentType, InterfaceType


TAG = __name__
logger = setup_logging()


class AccessToken:
    @staticmethod
    def _encode_text(text):
        encoded_text = parse.quote_plus(text)
        return encoded_text.replace("+", "%20").replace("*", "%2A").replace("%7E", "~")

    @staticmethod
    def _encode_dict(dic):
        keys = dic.keys()
        dic_sorted = [(key, dic[key]) for key in sorted(keys)]
        encoded_text = parse.urlencode(dic_sorted)
        return encoded_text.replace("+", "%20").replace("*", "%2A").replace("%7E", "~")

    @staticmethod
    def create_token(access_key_id, access_key_secret, timeout):
        parameters = {
            "AccessKeyId": access_key_id,
            "Action": "CreateToken",
            "Format": "JSON",
            "RegionId": "cn-shanghai",  # Using Shanghai territoryTokenAccess
            "SignatureMethod": "HMAC-SHA1",
            "SignatureNonce": str(uuid.uuid1()),
            "SignatureVersion": "1.0",
            "Timestamp": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
            "Version": "2019-02-28",
        }

        query_string = AccessToken._encode_dict(parameters)
        string_to_sign = (
            "GET"
            + "&"
            + AccessToken._encode_text("/")
            + "&"
            + AccessToken._encode_text(query_string)
        )

        secreted_string = hmac.new(
            bytes(access_key_secret + "&", encoding="utf-8"),
            bytes(string_to_sign, encoding="utf-8"),
            hashlib.sha1,
        ).digest()
        signature = base64.b64encode(secreted_string)
        signature = AccessToken._encode_text(signature)

        full_url = "http://nls-meta.cn-shanghai.aliyuncs.com/?Signature=%s&%s" % (
            signature,
            query_string,
        )

        import requests

        response = requests.get(full_url, timeout=timeout)
        if response.ok:
            root_obj = response.json()
            key = "Token"
            if key in root_obj:
                token = root_obj[key]["Id"]
                expire_time = root_obj[key]["ExpireTime"]
                return token, expire_time
        return None, None


class TTSProvider(TTSProviderBase):
    TTS_PARAM_CONFIG = [
        ("ttsVolume", "volume", 0, 100, 50, int),
        ("ttsRate", "speech_rate", -500, 500, 0, int),
        ("ttsPitch", "pitch_rate", -500, 500, 0, int),
    ]

    def __init__(self, config, delete_audio_file):
        super().__init__(config, delete_audio_file)

        # Set the interface type to streaming.
        self.interface_type = InterfaceType.DUAL_STREAM

        # Base configuration.
        self.access_key_id = config.get("access_key_id")
        self.access_key_secret = config.get("access_key_secret")
        self.appkey = config.get("appkey")
        self.format = config.get("format", "pcm")
        self.report_on_last = True

        # Voice configuration - CosyVoice large-model voices.
        if config.get("private_voice"):
            self.voice = config.get("private_voice")
        else:
            self.voice = config.get("voice", "longxiaochun")  # CosyVoiceDefault Sound

        # Audio parameter configuration.
        volume = config.get("volume", "50")
        self.volume = int(volume) if volume else 50

        speech_rate = config.get("speech_rate", "0")
        self.speech_rate = int(speech_rate) if speech_rate else 0

        pitch_rate = config.get("pitch_rate", "0")
        self.pitch_rate = int(pitch_rate) if pitch_rate else 0

        # Apply percentage adjustments if present; otherwise, use the public configuration.
        self._apply_percentage_params(config)

        # WebSocket configuration.
        self.host = config.get("host", "nls-gateway-cn-beijing.aliyuncs.com")
        # Use the ws protocol for internal addresses (containing -internal.aliyuncs.com);
        # the default protocol is wss.
        if "-internal." in self.host:
            self.ws_url = f"ws://{self.host}/ws/v1"
        else:
            # Use wss by default.
            self.ws_url = f"wss://{self.host}/ws/v1"
        self.ws = None
        self._monitor_task = None
        self.activate_session = False
        self.last_active_time = None

        # Dedicated TTS settings.
        self.task_id = uuid.uuid4().hex

        # Token management.
        if self.access_key_id and self.access_key_secret:
            self._refresh_token()
        else:
            self.token = config.get("token")
            self.expire_time = None

    def _refresh_token(self):
        """RefreshTokenAnd record the expiry time."""
        if self.access_key_id and self.access_key_secret:
            self.token, expire_time_str = AccessToken.create_token(
                self.access_key_id, self.access_key_secret, self.tts_timeout
            )
            if not expire_time_str:
                raise ValueError("Could not close temporary folder: %sTokenExpiry")

            expire_str = str(expire_time_str).strip()

            try:
                if expire_str.isdigit():
                    expire_time = datetime.fromtimestamp(int(expire_str))
                else:
                    expire_time = datetime.strptime(expire_str, "%Y-%m-%dT%H:%M:%SZ")
                self.expire_time = expire_time.timestamp() - 60
            except Exception as e:
                raise ValueError(f"Invalid Expiry Time Format: {expire_str}") from e
        else:
            self.expire_time = None

        if not self.token:
            raise ValueError("Could not initialise BonoboToken")

    def _is_token_expired(self):
        """InspectionTokenExpiry"""
        if not self.expire_time:
            return False
        return time.time() > self.expire_time

    async def _ensure_connection(self):
        """EnsureWebSocketConnection Available"""
        try:
            if self._is_token_expired():
                logger.bind(tag=TAG).warning("TokenExpired, auto refreshing...")
                self._refresh_token()
            current_time = time.time()
            if (
                self.ws
                and self.ws.close_code is None
                and current_time - self.last_active_time < 10
            ):
                # Reuse the connection for consecutive conversations only within ten seconds.
                self.task_id = uuid.uuid4().hex
                logger.bind(tag=TAG).debug(f"Use existing links..., task_id: {self.task_id}")
                return self.ws
            logger.bind(tag=TAG).debug("Start New Connection...")

            # Cancel the old listener task before establishing a new connection.
            await self._cancel_monitor_task()

            self.ws = await websockets.connect(
                self.ws_url,
                additional_headers={"X-NLS-Token": self.token},
                ping_interval=30,
                ping_timeout=10,
                close_timeout=10,
            )
            self.task_id = uuid.uuid4().hex
            logger.bind(tag=TAG).debug(f"WebSocketConnection established successfully, task_id: {self.task_id}")
            self.last_active_time = time.time()
            return self.ws
        except Exception as e:
            logger.bind(tag=TAG).error(f"Failed to create connection: {str(e)}")
            self.ws = None
            self.last_active_time = None
            raise

    def tts_text_priority_thread(self):
        """Streaming text processing threads"""
        while not self.conn.stop_event.is_set():
            try:
                message = self.tts_text_queue.get(timeout=1)

                if self.conn.client_abort:
                    try:
                        logger.bind(tag=TAG).info("Interrupted message received. Over.TTSText Processing Liner")
                        if self.activate_session:
                            asyncio.run_coroutine_threadsafe(
                                self.finish_session(),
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
                    # 初始化参数
                    try:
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
                            self.finish_session(),
                            loop=self.conn.loop,
                        )
                        future.result(timeout=self.tts_timeout)
                    except Exception as e:
                        logger.bind(tag=TAG).error(f"EndTTSSession failed: {str(e)}")
                        continue

            except queue.Empty:
                continue
            except Exception as e:
                logger.bind(tag=TAG).error(
                    f"ProcessTTSText Failed: {str(e)}, Type: {type(e).__name__}, Stack: {traceback.format_exc()}"
                )

    async def text_to_speak(self, text, _, sentence_id=None):
        """发送文本到TTS服务进行合成。sentence_id: 本段文本所属轮次。"""
        try:
            filtered_text = MarkdownCleaner.clean_markdown(text)

            if filtered_text:
                # Use sliding-window matching to handle replacement terms split across chunks.
                confirmed_texts, self._pending_prefix = self._match_stream_text(filtered_text)
                confirmed_texts = [txt for txt in confirmed_texts if txt]
                if not confirmed_texts:
                    return

                # 有文本时才开启会话；会话归属本次文本的轮次
                if not self.activate_session:
                    self.session_turn = sentence_id or getattr(self, "session_turn", None) or self.conn.sentence_id
                    await self.start_session(self.task_id)

                # 提交与执行之间可能已打断/换轮
                if sentence_id is not None and not self.is_turn_active(sentence_id):
                    return

                # 发送每个确定的文本片段
                for txt in confirmed_texts:
                    if self.ws:
                        run_request = {
                            "header": {
                                "message_id": uuid.uuid4().hex,
                                "task_id": self.task_id,
                                "namespace": "FlowingSpeechSynthesizer",
                                "name": "RunSynthesis",
                                "appkey": self.appkey,
                            },
                            "payload": {"text": txt},
                        }
                        await self.ws.send(json.dumps(run_request))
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

    async def start_session(self, task_id):
        logger.bind(tag=TAG).debug("Start Session～～")
        try:
            # Close the previous connection and create a new one if the prior session is active.
            if self.activate_session:
                await self.close()

            # Establish a new connection.
            await self._ensure_connection()

            # Start the listener task.
            if self._monitor_task is None or self._monitor_task.done():
                logger.bind(tag=TAG).debug("Start listening mission...")
                self._monitor_task = asyncio.create_task(self._start_monitor_tts_response())

            # Mark the session active only after the connection is ready, so that the old
            # listener task cannot reset the flag while exiting.
            self.activate_session = True

            start_request = {
                "header": {
                    "message_id": uuid.uuid4().hex,
                    "task_id": self.task_id,
                    "namespace": "FlowingSpeechSynthesizer",
                    "name": "StartSynthesis",
                    "appkey": self.appkey,
                },
                "payload": {
                    "voice": self.voice,
                    "format": self.format,
                    "sample_rate": self.conn.sample_rate,
                    "volume": self.volume,
                    "speech_rate": self.speech_rate,
                    "pitch_rate": self.pitch_rate,
                    "enable_subtitle": True,
                },
            }
            await self.ws.send(json.dumps(start_request))
            self.last_active_time = time.time()
            logger.bind(tag=TAG).debug("Session Start request sent")
        except Exception as e:
            logger.bind(tag=TAG).error(f"Failed to start session: {str(e)}")
            # Ensure resources are cleaned up.
            await self.close()
            raise

    async def finish_session(self):
        logger.bind(tag=TAG).debug(f"关闭会话～～{self.task_id}")
        try:
            if self.ws:
                stop_request = {
                    "header": {
                        "message_id": uuid.uuid4().hex,
                        "task_id": self.task_id,
                        "namespace": "FlowingSpeechSynthesizer",
                        "name": "StopSynthesis",
                        "appkey": self.appkey,
                    }
                }
                await self.ws.send(json.dumps(stop_request))
                logger.bind(tag=TAG).debug("Session close request sent")
                self.last_active_time = time.time()

        except Exception as e:
            logger.bind(tag=TAG).error(f"Closing Session Failed: {str(e)}")
            # Ensure resources are cleaned up.
            await self.close()
            raise

    async def close(self):
        """Resource cleansing"""
        await super().close()
        self.activate_session = False
        await self._cancel_monitor_task()

        if self.ws:
            try:
                await self.ws.close()
            except:
                pass
            self.ws = None
            self.last_active_time = None

    async def _start_monitor_tts_response(self):
        """监听TTS响应 - 长期运行"""
        self.ensure_encoder()
        try:
            while not self.conn.stop_event.is_set():
                try:
                    msg = await self.ws.recv()
                    self.last_active_time = time.time()

                    # 轮次用 start_session 绑定的会话快照（task_id 是连接级）
                    turn_id = getattr(self, "session_turn", None)
                    handler = self.opus_handler_for_sentence(turn_id)

                    if isinstance(msg, str):  # 文本控制消息
                        try:
                            data = json.loads(msg)
                            header = data.get("header", {})
                            event_name = header.get("name")
                            task_id = header.get("task_id")

                            # Handle responses only for the active session.
                            if task_id and self.task_id != task_id:
                                continue

                            if event_name == "SynthesisStarted":
                                logger.bind(tag=TAG).debug("TTSSynthesis started")
                                self.tts_audio_queue.put(
                                    (SentenceType.FIRST, [], None, turn_id)
                                )
                            elif event_name == "SentenceEnd":
                                # 发送缓存的数据
                                tts_text = self.get_tts_text(turn_id)
                                if tts_text:
                                    logger.bind(tag=TAG).info(
                                        f"Sentence speech generation succeeded： {tts_text}"
                                    )
                                    self.tts_audio_queue.put(
                                        (SentenceType.FIRST, [], tts_text, turn_id)
                                    )
                                    self.clear_tts_text(turn_id)
                            elif event_name == "SynthesisCompleted":
                                logger.bind(tag=TAG).debug(f"End of session～～")
                                self.activate_session = False
                                # 合成完成，flush编码器残帧，避免句尾丢帧
                                self.opus_encoder.encode_pcm_to_opus_stream(b"", True, handler)
                                self._process_before_stop_play_files(turn_id)
                        except json.JSONDecodeError:
                            logger.bind(tag=TAG).warning("Received invalidJSONMessage")
                    # Binary message (audio data).
                    elif isinstance(msg, (bytes, bytearray)):
                        self.opus_encoder.encode_pcm_to_opus_stream(msg, False, handler)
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

    def to_tts(self, text: str) -> list:
        """非流式TTS处理，用于测试及保存音频文件的场景"""
        self.ensure_encoder()
        # 临时编码器，不与 monitor 共享
        enc = self._new_encoder()
        try:
            # Create a new event loop.
            loop = asyncio.new_event_loop()
            asyncio.set_event_loop(loop)

            # Store the audio data.
            audio_data = []

            async def _generate_audio():
                # Refresh the token if needed.
                if self._is_token_expired():
                    self._refresh_token()

                # Establish the WebSocket connection.
                ws = await websockets.connect(
                    self.ws_url,
                    additional_headers={"X-NLS-Token": self.token},
                    ping_interval=30,
                    ping_timeout=10,
                    close_timeout=10,
                )
                try:
                    # Send the StartSynthesis request.
                    start_request = {
                        "header": {
                            "message_id": uuid.uuid4().hex,
                            "task_id": self.task_id,
                            "namespace": "FlowingSpeechSynthesizer",
                            "name": "StartSynthesis",
                            "appkey": self.appkey,
                        },
                        "payload": {
                            "voice": self.voice,
                            "format": self.format,
                            "sample_rate": self.conn.sample_rate,
                            "volume": self.volume,
                            "speech_rate": self.speech_rate,
                            "pitch_rate": self.pitch_rate,
                            "enable_subtitle": True,
                        },
                    }
                    await ws.send(json.dumps(start_request))

                    # Wait for the SynthesisStarted response.
                    synthesis_started = False
                    while not synthesis_started:
                        msg = await ws.recv()
                        if isinstance(msg, str):
                            data = json.loads(msg)
                            header = data.get("header", {})
                            if header.get("name") == "SynthesisStarted":
                                synthesis_started = True
                                logger.bind(tag=TAG).debug("TTSSynthesis started")
                            elif header.get("name") == "TaskFailed":
                                error_info = data.get("payload", {}).get(
                                    "error_info", {}
                                )
                                error_code = error_info.get("error_code")
                                error_message = error_info.get(
                                    "error_message", "Unknown error"
                                )
                                raise Exception(
                                    f"Starting Synth Failed: {error_code} - {error_message}"
                                )

                    # Send the text synthesis request.
                    filtered_text = MarkdownCleaner.clean_markdown(text)
                    if self._correct_words_pattern:
                        filtered_text = self._correct_words_pattern.sub(lambda m: self.correct_words[m.group(0)], filtered_text)
                    run_request = {
                        "header": {
                            "message_id": uuid.uuid4().hex,
                            "task_id": self.task_id,
                            "namespace": "FlowingSpeechSynthesizer",
                            "name": "RunSynthesis",
                            "appkey": self.appkey,
                        },
                        "payload": {"text": filtered_text},
                    }
                    await ws.send(json.dumps(run_request))

                    # Send the stop-synthesis request.
                    stop_request = {
                        "header": {
                            "message_id": uuid.uuid4().hex,
                            "task_id": self.task_id,
                            "namespace": "FlowingSpeechSynthesizer",
                            "name": "StopSynthesis",
                            "appkey": self.appkey,
                        }
                    }
                    await ws.send(json.dumps(stop_request))

                    # Receive audio data.
                    synthesis_completed = False
                    while not synthesis_completed:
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
                            event_name = header.get("name")
                            if event_name == "SynthesisCompleted":
                                synthesis_completed = True
                                # 合成完成，flush编码器残帧，避免句尾丢帧
                                enc.encode_pcm_to_opus_stream(
                                    b"",
                                    end_of_stream=True,
                                    callback=lambda opus: audio_data.append(opus)
                                )
                                logger.bind(tag=TAG).debug("TTS合成完成")
                            elif event_name == "TaskFailed":
                                error_info = data.get("payload", {}).get(
                                    "error_info", {}
                                )
                                error_code = error_info.get("error_code")
                                error_message = error_info.get(
                                    "error_message", "Unknown error"
                                )
                                raise Exception(
                                    f"Synth Failed: {error_code} - {error_message}"
                                )
                finally:
                    try:
                        await ws.close()
                    except:
                        pass

            loop.run_until_complete(_generate_audio())
            loop.close()

            return audio_data
        except Exception as e:
            logger.bind(tag=TAG).error(f"Failed to generate audio data: {str(e)}")
            return []
