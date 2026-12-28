import os
import time
import uuid
import json
import hmac
import queue
import base64
import hashlib
import asyncio
import traceback
import websockets

from asyncio import Task
from config.logger import setup_logging
from core.utils.tts import MarkdownCleaner
from urllib.parse import urlencode, urlparse
from core.providers.tts.base import TTSProviderBase
from core.providers.tts.dto.dto import SentenceType, ContentType, InterfaceType

TAG = __name__
logger = setup_logging()


class XunfeiWSAuth:
    @staticmethod
    def create_auth_url(api_key, api_secret, api_url):
        """Generate twilightWebSocketAuthenticationURL"""
        parsed_url = urlparse(api_url)
        host = parsed_url.netloc
        path = parsed_url.path

        # Get the UTC time; Xunfei requires RFC 1123 format.
        now = time.gmtime()
        date = time.strftime('%a, %d %b %Y %H:%M:%S GMT', now)

        # Build the signature string.
        signature_origin = f"host: {host}\ndate: {date}\nGET {path} HTTP/1.1"

        # Calculate the signature.
        signature_sha = hmac.new(
            api_secret.encode('utf-8'),
            signature_origin.encode('utf-8'),
            digestmod=hashlib.sha256
        ).digest()
        signature_sha_base64 = base64.b64encode(signature_sha).decode(encoding='utf-8')

        # Build the authorization value.
        authorization_origin = f'api_key="{api_key}", algorithm="hmac-sha256", headers="host date request-line", signature="{signature_sha_base64}"'
        authorization = base64.b64encode(authorization_origin.encode('utf-8')).decode(encoding='utf-8')

        # Build the final WebSocket URL.
        v = {
            "authorization": authorization,
            "date": date,
            "host": host
        }
        url = api_url + '?' + urlencode(v)
        return url


class TTSProvider(TTSProviderBase):
    TTS_PARAM_CONFIG = [
        ("ttsVolume", "volume", 0, 100, 50, int),
        ("ttsRate", "speed", 0, 100, 50, int),
        ("ttsPitch", "pitch", 0, 100, 50, int),
    ]

    def __init__(self, config, delete_audio_file):
        super().__init__(config, delete_audio_file)

        # Set the interface type to streaming.
        self.interface_type = InterfaceType.DUAL_STREAM

        # Base configuration.
        self.app_id = config.get("app_id")
        self.api_key = config.get("api_key")
        self.api_secret = config.get("api_secret")
        self.report_on_last = True

        # Interface URL.
        self.api_url = config.get("api_url", "wss://cbm01.cn-huabei-1.xf-yun.com/v1/private/mcd9m97e6")

        # Voice configuration.
        self.voice = config.get("voice", "x5_lingxiaoxuan_flow")
        if config.get("private_voice"):
            self.voice = config.get("private_voice")

        # Audio parameter configuration.
        speed = config.get("speed", "50")
        self.speed = int(speed) if speed else 50

        volume = config.get("volume", "50")
        self.volume = int(volume) if volume else 50

        pitch = config.get("pitch", "50")
        self.pitch = int(pitch) if pitch else 50

        # Apply percentage adjustments if present; otherwise, use the public configuration.
        self._apply_percentage_params(config)

        # Audio encoding configuration.
        self.format = config.get("format", "raw")

        # Spoken-language configuration.
        self.oral_level = config.get("oral_level", "mid")

        spark_assist = config.get("spark_assist", "1")
        self.spark_assist = int(spark_assist) if spark_assist else 1

        stop_split = config.get("stop_split", "0")
        self.stop_split = int(stop_split) if stop_split else 0

        remain = config.get("remain", "0")
        self.remain = int(remain) if remain else 0

        # WebSocket configuration.
        self.ws = None
        self._monitor_task = None
        self.activate_session = False

        # Sequence-number management.
        self.text_seq = 0

        # Validate required parameters.
        if not all([self.app_id, self.api_key, self.api_secret]):
            raise ValueError("Taffy!TTSRequire Configurationapp_id、api_keyandapi_secret")

    async def _ensure_connection(self):
        """Create NewWebSocketConnection"""
        try:
            logger.bind(tag=TAG).debug("Start New Connection...")

            # Generate the authenticated URL.
            auth_url = XunfeiWSAuth.create_auth_url(
                self.api_key, self.api_secret, self.api_url
            )

            self.ws = await websockets.connect(
                auth_url,
                ping_interval=30,
                ping_timeout=10,
                close_timeout=10,
            )
            logger.bind(tag=TAG).debug("WebSocketConnection established successfully")
            return self.ws
        except Exception as e:
            logger.bind(tag=TAG).error(f"Failed to create connection: {str(e)}")
            self.ws = None
            raise

    def tts_text_priority_thread(self):
        """Streaming text processing threads"""
        while not self.conn.stop_event.is_set():
            try:
                message = self.tts_text_queue.get(timeout=1)

                if self.conn.client_abort:
                    logger.bind(tag=TAG).info("Interrupted message received. Over.TTSText Processing Liner")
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
                    # 重置序列号
                    self.text_seq = 0
                # Increment the sequence number.
                self.text_seq += 1

                if message.sentence_type == SentenceType.FIRST:
                    # Initialize parameters; establish the connection when text arrives.
                    try:
                        if self.activate_session:
                            # 打断后激活标志可能残留，强制收尾重建
                            future = asyncio.run_coroutine_threadsafe(
                                self.close(),
                                loop=self.conn.loop,
                            )
                            future.result(timeout=self.tts_timeout)
                        # 旧监听任务已停，再复位共享编码器
                        self.reset_stream_state()
                        if not getattr(self.conn, "sentence_id", None):
                            self.conn.sentence_id = uuid.uuid4().hex
                            logger.bind(tag=TAG).debug(f"Automatically generate new SessionID: {self.conn.sentence_id}")
                        self.before_stop_play_files.clear()
                    except Exception as e:
                        logger.bind(tag=TAG).error(f"Ready.TTSStatus Failed: {str(e)}")

                # Process the text content.
                if ContentType.TEXT == message.content_type:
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
                            # Do not use continue so subsequent processing is not interrupted.

                # Process the file content.
                if ContentType.FILE == message.content_type:
                    logger.bind(tag=TAG).info(
                        f"Add audio file to playlist: {message.content_file}"
                    )
                    if message.content_file and os.path.exists(message.content_file):
                        # Process file audio data first.
                        self._process_audio_file_stream(message.content_file, callback=lambda audio_data: self.handle_audio_file(audio_data, message.content_detail))

                # Handle the end of the session.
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
                        asyncio.run_coroutine_threadsafe(
                            self.finish_session(message.sentence_id),
                            loop=self.conn.loop,
                        )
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

                # 会话归属本次文本的轮次
                if not self.activate_session:
                    await self.start_session(
                        sentence_id or getattr(self, "session_turn", None) or self.conn.sentence_id
                    )

                # 提交与执行之间可能已打断/换轮
                if sentence_id is not None and not self.is_turn_active(sentence_id):
                    return

                # Send each confirmed text segment.
                for txt in confirmed_texts:
                    if self.ws:
                        # Send the text synthesis request.
                        run_request = self._build_base_request(status=1, text=txt)
                        await self.ws.send(json.dumps(run_request))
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
        logger.bind(tag=TAG).debug(f"Start Session～～{session_id}")
        try:
            # 本会话绑定启动时的轮次
            self.session_turn = session_id
            # 上个会话处于激活状态时关闭上个连接新建链接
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

            # Start frame numbering at 1 to avoid conflicts with subsequent text frames.
            self.text_seq = 1
            start_request = self._build_base_request(status=0)

            await self.ws.send(json.dumps(start_request))
            self.text_seq += 1
            logger.bind(tag=TAG).debug("Session Start request sent")
        except Exception as e:
            logger.bind(tag=TAG).error(f"Failed to start session: {str(e)}")
            # Ensure resources are cleaned up.
            await self.close()
            raise

    async def finish_session(self, session_id):
        logger.bind(tag=TAG).debug(f"Close Session～～{session_id}")
        try:
            if self.ws:
                # Send the end-of-session request.
                stop_request = self._build_base_request(status=2)
                await self.ws.send(json.dumps(stop_request))
                logger.bind(tag=TAG).debug("Session close request sent")

                if self._monitor_task:
                    try:
                        await self._monitor_task
                    except Exception as e:
                        logger.bind(tag=TAG).error(f"An error occurred while waiting for the wiretaps to be completed: {str(e)}")
                    finally:
                        self._monitor_task = None
        except Exception as e:
            logger.bind(tag=TAG).error(f"Closing Session Failed: {str(e)}")
            await self.close()
            raise

    async def close(self):
        """Resource cleansing"""
        await super().close()
        self.activate_session = False
        if self._monitor_task:
            try:
                self._monitor_task.cancel()
                await self._monitor_task
            except asyncio.CancelledError:
                pass
            except Exception as e:
                logger.bind(tag=TAG).warning(f"Cancel bug in listening on close: {e}")
            self._monitor_task = None

        if self.ws:
            try:
                await self.ws.close()
            except:
                pass
            self.ws = None

    async def _start_monitor_tts_response(self):
        """监听TTS响应"""
        self.ensure_encoder()
        try:
            while not self.conn.stop_event.is_set():
                try:
                    msg = await self.ws.recv()

                    # Check whether the client aborted.
                    if self.conn.client_abort:
                        logger.bind(tag=TAG).info("We've got a break.TTSResponse")
                        break

                    try:
                        data = json.loads(msg)
                        header = data.get("header", {})
                        code = header.get("code")

                        if code == 0:
                            payload = data.get("payload", {})
                            audio_payload = payload.get("audio", {})

                            if audio_payload:
                                status = audio_payload.get("status", 0)
                                audio_data = audio_payload.get("audio", "")
                                turn_id = getattr(self, "session_turn", None)
                                handler = self.opus_handler_for_sentence(turn_id)
                                if status == 0:
                                    logger.bind(tag=TAG).debug("TTSSynthesis started")
                                    self.tts_audio_queue.put(
                                        (SentenceType.FIRST, [], None, turn_id)
                                    )
                                elif status == 2:
                                    logger.bind(tag=TAG).debug("Received end-state audio data，TTSSynth Completed")
                                    self.activate_session = False
                                    # 合成完成，flush编码器残帧，避免句尾丢帧
                                    self.opus_encoder.encode_pcm_to_opus_stream(b"", True, handler)
                                    self._process_before_stop_play_files(turn_id)
                                    break
                                else:
                                    tts_text = self.get_tts_text(turn_id)
                                    if tts_text:
                                        logger.bind(tag=TAG).info(
                                            f"Sentence speech generation succeeded： {tts_text}"
                                        )
                                        self.tts_audio_queue.put(
                                            (SentenceType.FIRST, [], tts_text, turn_id)
                                        )
                                        self.clear_tts_text(turn_id)
                                    try:
                                        audio_bytes = base64.b64decode(audio_data)
                                        self.opus_encoder.encode_pcm_to_opus_stream(
                                            audio_bytes, False, handler
                                        )

                                    except Exception as e:
                                        logger.bind(tag=TAG).error(f"Failed to process audio data: {e}")

                        else:
                            message = header.get("message", "Unknown error")
                            logger.bind(tag=TAG).error(f"TTSSynth Error: {code} - {message}")
                            break

                    except json.JSONDecodeError:
                        logger.bind(tag=TAG).warning("Received invalidJSONMessage")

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
                # Generate the authenticated URL.
                auth_url = XunfeiWSAuth.create_auth_url(
                    self.api_key, self.api_secret, self.api_url
                )

                # Establish the WebSocket connection.
                ws = await websockets.connect(
                    auth_url,
                    ping_interval=30,
                    ping_timeout=10,
                    close_timeout=10,
                )

                try:
                    filtered_text = MarkdownCleaner.clean_markdown(text)
                    if self._correct_words_pattern:
                        filtered_text = self._correct_words_pattern.sub(lambda m: self.correct_words[m.group(0)], filtered_text)

                    text_request = self._build_base_request(status=2,text=filtered_text)

                    await ws.send(json.dumps(text_request))

                    task_finished = False
                    while not task_finished:
                        msg = await ws.recv()

                        data = json.loads(msg)
                        header = data.get("header", {})
                        code = header.get("code")

                        if code == 0:
                            payload = data.get("payload", {})
                            audio_payload = payload.get("audio", {})
                            if audio_payload:
                                status = audio_payload.get("status", 0)
                                audio_base64 = audio_payload.get("audio", "")
                                if status == 1:
                                    try:
                                        audio_bytes = base64.b64decode(audio_base64)
                                        enc.encode_pcm_to_opus_stream(
                                            audio_bytes,
                                            end_of_stream=False,
                                            callback=lambda opus: audio_data.append(opus)
                                        )
                                    except Exception as e:
                                        logger.bind(tag=TAG).error(f"Failed to process audio data: {e}")
                                elif status == 2:
                                    task_finished = True
                                    # 任务完成，flush编码器残帧，避免句尾丢帧
                                    enc.encode_pcm_to_opus_stream(
                                        b"",
                                        end_of_stream=True,
                                        callback=lambda opus: audio_data.append(opus)
                                    )
                                    logger.bind(tag=TAG).debug("TTS任务完成")

                        else:
                            message = header.get("message", "Unknown error")
                            raise Exception(f"Synth Failed: {code} - {message}")

                finally:
                    # Clean up resources.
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

    def _build_base_request(self, status, text=" "):
        """Build Foundation Request Structure"""
        return {
            "header": {
                "app_id": self.app_id,
                "status": status,
            },
            "parameter": {
                "oral": {
                    "oral_level": self.oral_level,
                    "spark_assist": self.spark_assist,
                    "stop_split": self.stop_split,
                    "remain": self.remain
                },
                "tts": {
                    "vcn": self.voice,
                    "speed": self.speed,
                    "volume": self.volume,
                    "pitch": self.pitch,
                    "bgs": 0,
                    "reg": 0,
                    "rdn": 0,
                    "rhy": 0,
                    "audio": {
                        "encoding": self.format,
                        "sample_rate": self.conn.sample_rate,
                        "channels": 1,
                        "bit_depth": 16,
                        "frame_size": 0
                    }
                }
            },
            "payload": {
                "text": {
                    "encoding": "utf8",
                    "compress": "raw",
                    "format": "plain",
                    "status": status,
                    "seq": self.text_seq,
                    "text": base64.b64encode(text.encode('utf-8')).decode('utf-8')
                }
            }
        }
