import os
import re
import math
import uuid
import queue
import asyncio
import threading
import traceback

from datetime import datetime
from core.utils import textUtils
from typing import Callable, Any, Optional
from abc import ABC, abstractmethod
from config.logger import setup_logging
from core.utils import opus_encoder_utils
from core.utils import pcm_encoder_utils
from core.utils.tts import MarkdownCleaner, convert_percentage_to_range
from core.utils.output_counter import add_device_output
from core.handle.reportHandle import enqueue_tts_report
from core.handle.sendAudioHandle import sendAudioMessage
from core.utils.util import audio_bytes_to_data_stream, audio_to_data_stream
from core.providers.tts.dto.dto import (
    TTSMessageDTO,
    SentenceType,
    ContentType,
    InterfaceType,
)

TAG = __name__
logger = setup_logging()


class TTSProviderBase(ABC):
    def __init__(self, config, delete_audio_file):
        self.interface_type = InterfaceType.NON_STREAM
        self.conn = None
        self.delete_audio_file = delete_audio_file
        self.audio_file_type = "wav"
        self.output_file = config.get("output_dir", "tmp/")
        self.tts_timeout = float(config.get("tts_timeout", 15))
        if not math.isfinite(self.tts_timeout) or self.tts_timeout <= 0:
            raise ValueError("tts_timeout must be a positive finite number")
        self.tts_text_queue = queue.Queue()
        self.tts_audio_queue = queue.Queue()
        self.tts_audio_first_sentence = True
        self.before_stop_play_files = []
        self.report_on_last = False
        # Map sentence_id to text so streaming TTS can retrieve the correct subtitles.
        self._sentence_text_map = {}
        # Load replacement terms for one-pass regular-expression replacement.
        raw_words = config.get("correct_words", [])
        self.correct_words = {}
        for item in raw_words:
            parts = item.split("|", 1)
            if len(parts) == 2:
                self.correct_words[parts[0]] = parts[1]
        # Build a regular expression that prefers the longest match (sort, escape, and join).
        if self.correct_words:
            # Sort keys by descending length so longer terms match first and shorter ones do not interfere.
            sorted_keys = sorted(self.correct_words.keys(), key=len, reverse=True)
            pattern_str = "|".join(re.escape(k) for k in sorted_keys)
            self._correct_words_pattern = re.compile(pattern_str)
            # Build a reverse replacement regex to restore the original text from
            # TTS-rewritten text for subtitle display.
            reverse_map = {v: k for k, v in self.correct_words.items()}
            sorted_reverse_keys = sorted(reverse_map.keys(), key=len, reverse=True)
            reverse_pattern_str = "|".join(re.escape(k) for k in sorted_reverse_keys)
            self._reverse_words_pattern = re.compile(reverse_pattern_str)
            self._reverse_words_map = reverse_map
            # Streaming sliding window: group replacement terms by first character for quick lookup.
            self._words_by_first_char = {}
            for key in sorted_keys:  # Keys are sorted by descending length to prioritize longer matches.
                first_char = key[0] if key else ""
                if first_char not in self._words_by_first_char:
                    self._words_by_first_char[first_char] = []
                self._words_by_first_char[first_char].append(key)
        else:
            self._correct_words_pattern = None
            self._reverse_words_pattern = None
            self._reverse_words_map = None

        # Streaming sliding window: buffered text awaiting a match.
        self._pending_prefix = ""
        self.tts_text_buff = []
        self.punctuations = (
            "。",
            "？",
            "?",
            "！",
            "!",
            "；",
            ";",
            "：",
        )
        self.first_sentence_punctuations = (
            "，",
            "~",
            "、",
            ",",
            "。",
            "？",
            "?",
            "！",
            "!",
            "；",
            ";",
            "：",
        )
        self.processed_chars = 0
        self.is_first_sentence = True

    def generate_filename(self, extension=".wav"):
        return os.path.join(
            self.output_file,
            f"tts-{datetime.now().date()}@{uuid.uuid4().hex}{extension}",
        )

    def is_turn_active(self, sentence_id):
        """轮次是否仍有效：未被打断且未换轮。"""
        return not self.conn.client_abort and sentence_id == self.conn.sentence_id

    def opus_handler_for_sentence(self, sentence_id):
        """捕获来源轮次，编码回调不得用共享 ID 给旧音频重新贴标签。"""
        def handle(opus_data):
            if not self.is_turn_active(sentence_id):
                return
            self.tts_audio_queue.put((SentenceType.MIDDLE, opus_data, None, sentence_id))

        return handle

    def handle_audio_file(self, file_audio: bytes, text):
        self.before_stop_play_files.append((file_audio, text))

    def output_is_opus(self) -> bool:
        return getattr(self.conn, "audio_format", "opus") != "pcm"

    def _new_encoder(self):
        """按连接格式新建编码器（需要独立状态时代替共享 opus_encoder）"""
        rate = getattr(self.conn, "sample_rate", 24000)
        if self.output_is_opus():
            return opus_encoder_utils.OpusEncoderUtils(
                sample_rate=rate, channels=1, frame_size_ms=60
            )
        return pcm_encoder_utils.PcmFrameEncoder(
            sample_rate=rate, channels=1, frame_size_ms=60
        )

    def ensure_encoder(self):
        """按连接格式/采样率返回编码器，未变化则复用；采样率取 conn.sample_rate"""
        rate = getattr(self.conn, "sample_rate", 24000)
        encoder = getattr(self, "opus_encoder", None)
        if (
            encoder is not None
            and isinstance(encoder, pcm_encoder_utils.PcmFrameEncoder)
            == (not self.output_is_opus())
            and encoder.sample_rate == rate
        ):
            return encoder
        self.opus_encoder = self._new_encoder()
        return self.opus_encoder

    def to_tts_stream(self, text, opus_handler: Callable[[bytes], None] = None) -> None:
        self.ensure_encoder()
        # 保留原始文本用于显示/上报
        original_text = text
        text = MarkdownCleaner.clean_markdown(text)
        # Replace in one regex pass to avoid repeated iteration and partial-match issues.
        if self._correct_words_pattern:
            text = self._correct_words_pattern.sub(lambda m: self.correct_words[m.group(0)], text)
        max_repeat_time = 5
        if self.delete_audio_file:
            # Convert files that need to be deleted directly to audio data.
            while max_repeat_time > 0:
                try:
                    audio_bytes = asyncio.run(self.text_to_speak(text, None))
                    if audio_bytes:
                        # Use the original text for display and reporting.
                        self.tts_audio_queue.put((SentenceType.FIRST, None, original_text, getattr(self, 'current_sentence_id', None)))
                        audio_bytes_to_data_stream(
                            audio_bytes,
                            file_type=self.audio_file_type,
                            is_opus=self.output_is_opus(),
                            callback=opus_handler,
                            sample_rate=self.conn.sample_rate,
                            opus_encoder=None,
                        )
                        break
                    else:
                        max_repeat_time -= 1
                except Exception as e:
                    logger.bind(tag=TAG).warning(
                        f"Voice generation failed after {5 - max_repeat_time + 1} attempts: {original_text}, error: {e}"
                    )
                    max_repeat_time -= 1
            if max_repeat_time > 0:
                logger.bind(tag=TAG).info(
                    f"Voice generation succeeded after {5 - max_repeat_time} retries: {original_text}"
                )
            else:
                logger.bind(tag=TAG).error(
                    f"Voice generation failed: {original_text}. Check the network or service."
                )
            return None
        else:
            tmp_file = self.generate_filename()
            try:
                while not os.path.exists(tmp_file) and max_repeat_time > 0:
                    try:
                        asyncio.run(self.text_to_speak(text, tmp_file))
                    except Exception as e:
                        logger.bind(tag=TAG).warning(
                            f"Voice generation failed after {5 - max_repeat_time + 1} attempts: {original_text}, error: {e}"
                        )
                        # Delete the file if processing did not succeed.
                        if os.path.exists(tmp_file):
                            os.remove(tmp_file)
                        max_repeat_time -= 1

                if max_repeat_time > 0:
                    logger.bind(tag=TAG).info(
                        f"Voice generation succeeded after {5 - max_repeat_time} retries: {original_text} ({tmp_file})"
                    )
                else:
                    logger.bind(tag=TAG).error(
                        f"Voice generation failed: {original_text}. Check the network or service."
                    )
                self.tts_audio_queue.put((SentenceType.FIRST, None, original_text, getattr(self, 'current_sentence_id', None)))
                self._process_audio_file_stream(tmp_file, callback=opus_handler)
            except Exception as e:
                logger.bind(tag=TAG).error(f"Failed to generate TTS file: {e}")
                return None

    def to_tts(self, text):
        self.ensure_encoder()
        # 保留原始文本用于日志/显示
        original_text = text
        text = MarkdownCleaner.clean_markdown(text)
        if self._correct_words_pattern:
            text = self._correct_words_pattern.sub(lambda m: self.correct_words[m.group(0)], text)
        max_repeat_time = 5
        if self.delete_audio_file:
            # Convert files that need to be deleted directly to audio data.
            while max_repeat_time > 0:
                try:
                    audio_bytes = asyncio.run(self.text_to_speak(text, None))
                    if audio_bytes:
                        audio_datas = []
                        audio_bytes_to_data_stream(
                            audio_bytes,
                            file_type=self.audio_file_type,
                            is_opus=self.output_is_opus(),
                            callback=lambda data: audio_datas.append(data),
                            sample_rate=self.conn.sample_rate,
                            opus_encoder=None,
                        )
                        return audio_datas
                    else:
                        max_repeat_time -= 1
                except Exception as e:
                    logger.bind(tag=TAG).warning(
                        f"Voice generation failed after {5 - max_repeat_time + 1} attempts: {original_text}, error: {e}"
                    )
                    max_repeat_time -= 1
            if max_repeat_time > 0:
                logger.bind(tag=TAG).info(
                    f"Voice generation succeeded after {5 - max_repeat_time} retries: {original_text}"
                )
            else:
                logger.bind(tag=TAG).error(
                    f"Voice generation failed: {original_text}. Check the network or service."
                )
            return None
        else:
            tmp_file = self.generate_filename()
            try:
                while not os.path.exists(tmp_file) and max_repeat_time > 0:
                    try:
                        asyncio.run(self.text_to_speak(text, tmp_file))
                    except Exception as e:
                        logger.bind(tag=TAG).warning(
                            f"Voice generation failed after {5 - max_repeat_time + 1} attempts: {original_text}, error: {e}"
                        )
                        # Delete the file if processing did not succeed.
                        if os.path.exists(tmp_file):
                            os.remove(tmp_file)
                        max_repeat_time -= 1

                if max_repeat_time > 0:
                    logger.bind(tag=TAG).info(
                        f"Voice generation succeeded after {5 - max_repeat_time} retries: {original_text} ({tmp_file})"
                    )
                else:
                    logger.bind(tag=TAG).error(
                        f"Voice generation failed: {original_text}. Check the network or service."
                    )

                return tmp_file
            except Exception as e:
                logger.bind(tag=TAG).error(f"Failed to generate TTS file: {e}")
                return None

    @abstractmethod
    async def text_to_speak(self, text, output_file):
        pass

    def audio_to_pcm_data_stream(
        self, audio_file_path, callback: Callable[[Any], Any] = None
    ):
        """Convert audio files toPCMEncode"""
        return audio_to_data_stream(audio_file_path, is_opus=False, callback=callback, sample_rate=self.conn.sample_rate, opus_encoder=None)

    def audio_to_opus_data_stream(
        self, audio_file_path, callback: Callable[[Any], Any] = None
    ):
        """音频文件转 Opus；编码器每次新建，避免与流式线程共用"""
        return audio_to_data_stream(audio_file_path, is_opus=True, callback=callback, sample_rate=self.conn.sample_rate)

    def tts_one_sentence(
        self,
        conn,
        content_type,
        content_detail=None,
        content_file=None,
        sentence_id=None,
    ):
        """Send a message."""
        if not sentence_id:
            if conn.sentence_id:
                sentence_id = conn.sentence_id
            else:
                sentence_id = str(uuid.uuid4().hex)
                conn.sentence_id = sentence_id
        # Split single-sentence text into segments.
        segments = re.split(r"([。！？!?；;\n])", content_detail)
        for seg in segments:
            self.tts_text_queue.put(
                TTSMessageDTO(
                    sentence_id=sentence_id,
                    sentence_type=SentenceType.MIDDLE,
                    content_type=content_type,
                    content_detail=seg,
                    content_file=content_file,
                )
            )

    async def open_audio_channels(self, conn):
        self.conn = conn
        # 双流线程直接引用，先建编码器
        self.ensure_encoder()

        # TTS consumer thread.
        self.tts_priority_thread = threading.Thread(
            target=self.tts_text_priority_thread, daemon=True
        )
        self.tts_priority_thread.start()

        # Audio playback consumer thread.
        self.audio_play_priority_thread = threading.Thread(
            target=self._audio_play_priority_thread, daemon=True
        )
        self.audio_play_priority_thread.start()

    def store_tts_text(self, sentence_id, text):
        """Storage Assign sentence_id corresponding text, for flowTTSGet the correct subtitle text

        Args:
            sentence_id: SessionID
            text: Text to store
        """
        if sentence_id and text:
            self._sentence_text_map[sentence_id] = text
            # Keep only the five most recent items to prevent memory leaks.
            if len(self._sentence_text_map) > 5:
                oldest = next(iter(self._sentence_text_map))
                del self._sentence_text_map[oldest]

    def get_tts_text(self, sentence_id):
        """Get Assigned sentence_id Corresponding Text

        Args:
            sentence_id: SessionID

        Returns:
            str: corresponding text, if no return exists None
        """
        return self._sentence_text_map.get(sentence_id)

    def clear_tts_text(self, sentence_id):
        """Clear Assigned sentence_id text

        Args:
            sentence_id: SessionID
        """
        if sentence_id in self._sentence_text_map:
            del self._sentence_text_map[sentence_id]

    def _restore_original_text(self, text):
        if not self._reverse_words_pattern or not text:
            return text
        return self._reverse_words_pattern.sub(
            lambda m: self._reverse_words_map[m.group(0)], text
        )

    # Use non-streaming processing by default.
    # Override this in subclasses for streaming processing.
    def tts_text_priority_thread(self):
        while not self.conn.stop_event.is_set():
            try:
                message = self.tts_text_queue.get(timeout=1)
                if self.conn.client_abort:
                    logger.bind(tag=TAG).info("Interrupted message received. Over.TTSText Processing Liner")
                    continue
                # Filter stale messages by checking whether sentence_id matches.
                if message.sentence_id != self.conn.sentence_id:
                    continue
                opus_handler = self.opus_handler_for_sentence(message.sentence_id)
                if message.sentence_type == SentenceType.FIRST:
                    self.current_sentence_id = message.sentence_id
                    self.processed_chars = 0
                    self.tts_text_buff = []
                    self.is_first_sentence = True
                    self.tts_audio_first_sentence = True
                    self.before_stop_play_files.clear()
                elif ContentType.TEXT == message.content_type:
                    self.tts_text_buff.append(message.content_detail)
                    while True:
                        segment_text = self._get_segment_text()
                        if not segment_text:
                            break
                        self.to_tts_stream(segment_text, opus_handler=opus_handler)
                elif ContentType.FILE == message.content_type:
                    self._process_remaining_text_stream(opus_handler=opus_handler)
                    tts_file = message.content_file
                    if tts_file and os.path.exists(tts_file):
                        self._process_audio_file_stream(
                            tts_file, callback=opus_handler
                        )
                if message.sentence_type == SentenceType.LAST:
                    self._process_remaining_text_stream(opus_handler=opus_handler)
                    self.tts_audio_queue.put(
                        (message.sentence_type, [], message.content_detail, message.sentence_id)
                    )

            except queue.Empty:
                continue
            except Exception as e:
                logger.bind(tag=TAG).error(
                    f"ProcessTTSText Failed: {str(e)}, Type: {type(e).__name__}, Stack: {traceback.format_exc()}"
                )
                continue

    def _audio_play_priority_thread(self):
        # Text and audio accumulated for reporting.
        enqueue_text = None
        enqueue_audio = []
        while not self.conn.stop_event.is_set():
            text = None
            try:
                try:
                    item = self.tts_audio_queue.get(timeout=0.1)
                    if len(item) == 4:
                        sentence_type, audio_datas, text, sentence_id = item
                    else:
                        sentence_type, audio_datas, text = item
                        sentence_id = None
                except queue.Empty:
                    if self.conn.stop_event.is_set():
                        break
                    continue

                if self.conn.client_abort:
                    logger.bind(tag=TAG).debug("We've got a break signal. Skip current audio data.")
                    enqueue_text, enqueue_audio = None, []
                    continue

                if sentence_id is not None and sentence_id != self.conn.sentence_id:
                    # 丢弃旧轮残留时同步清理上报缓冲，防止混入下一轮上报
                    enqueue_text, enqueue_audio = None, []
                    continue

                # 收到下一个文本开始或会话结束时进行上报
                if sentence_type is not SentenceType.MIDDLE:
                    if self.report_on_last:
                        # Accumulation mode is for TTS providers that use one audio stream
                        # throughout (such as seed-tts-2.0). Record text on FIRST, keep
                        # accumulating audio, and report everything together on LAST.
                        if text:
                            enqueue_text = text
                        if sentence_type == SentenceType.LAST:
                            enqueue_tts_report(self.conn, enqueue_text, enqueue_audio)
                            enqueue_audio = []
                            enqueue_text = None
                    else:
                        # Non-accumulation mode: report each sentence separately.
                        if enqueue_text is not None:
                            enqueue_tts_report(self.conn, enqueue_text, enqueue_audio)
                        enqueue_audio = []
                        enqueue_text = text

                # Collect audio data for reporting.
                if isinstance(audio_datas, bytes):
                    enqueue_audio.append(audio_datas)

                # Send the audio.
                future = asyncio.run_coroutine_threadsafe(
                    sendAudioMessage(self.conn, sentence_type, audio_datas, text, sentence_id),
                    self.conn.loop,
                )
                future.result()

                # Record output and report it.
                if self.conn.max_output_size > 0 and text:
                    add_device_output(self.conn.headers.get("device-id"), len(text))

            except Exception as e:
                logger.bind(tag=TAG).error(f"audio_play_priority_thread: {text} {e}")

    async def start_session(self, session_id):
        pass

    async def finish_session(self, session_id):
        pass

    async def close(self):
        """Resource clean-up methodology"""
        self._sentence_text_map.clear()
        if hasattr(self, "ws") and self.ws:
            await self.ws.close()

    # Closing quotes/brackets and their corresponding opening symbols.
    _QUOTE_PAIRS = (
        ("「", "」"),
        ("『", "』"),
        ("“", "”"),
        ('"', '"'),
        ("（", "）"),
        ("《", "》"),
        ("«", "»"),
        ("„", "“"),
        ("【", "】"),
        ("〈", "〉"),
        ("［", "］"),
        ("[", "]"),
    )
    # Note: “ (U+201C) has two meanings: it is an opening quote in Chinese (paired with ”),
    # but a closing quote in German „…“. Counting cannot resolve this conflict, so
    # German sentences are handled conservatively by postponing splits when unbalanced
    # (flush provides the final fallback).
    _CLOSERS = '」』”》）"»“】〉］]'
    _QUOTE_CHARS = "".join(ch for pair in _QUOTE_PAIRS for ch in pair)
    # 数字内部的分隔符不是句末：1,280 / 1，280 的逗号，15：30 的冒号。
    _NUMERIC_COMMAS = frozenset(",，")
    _NUMERIC_COLONS = frozenset("：")

    @classmethod
    def _is_numeric_separator(cls, text: str, index: int) -> bool:
        """数字里的逗号、冒号不能当断句点。

        千分位（1,280、1，280）和时刻（15：30）要留在同一段里交给 TTS。
        分隔符紧跟在数字后面、后一个字符还没到时也先不切，避免流式把
        1,280 切成「1」；后一个字符到达后，只有数字才确认它是数字分隔符。
        """
        if index <= 0 or not text[index - 1].isdigit():
            return False
        ch = text[index]
        if ch not in cls._NUMERIC_COMMAS and ch not in cls._NUMERIC_COLONS:
            return False
        return index + 1 >= len(text) or text[index + 1].isdigit()

    @classmethod
    def _quote_safe_cut(cls, text: str, pos: int, punctuations) -> int:
        """Avoid dividing within quotation marks (e.g. 「わぁ！」って / “Okay! He said:）。

        A closing quote followed by sentence-ending punctuation is a valid boundary.
        If the candidate is inside an unclosed quote, or text continues after a
        closing quote before the next punctuation mark, return -1 as unsafe and wait.
        """
        if not any(ch in cls._QUOTE_CHARS for ch in text):
            # With no quotes or brackets in the text, there are no unclosed pairs to carry;
            # the candidate position is therefore safe.
            return pos
        candidates = [pos] + [
            i
            for i, ch in enumerate(text)
            if i > pos and ch in punctuations and not cls._is_numeric_separator(text, i)
        ]
        for candidate in candidates:
            end = candidate + 1
            carried_closer = False
            while end < len(text) and (
                text[end] in cls._CLOSERS or text[end] in punctuations
            ):
                if text[end] in cls._CLOSERS:
                    carried_closer = True
                end += 1
            segment = text[:end]
            # Detect paired quotes (such as 「」) by counting the difference; detect
            # symmetric quotes (such as ") by checking parity.
            balanced = True
            for opener, closer in cls._QUOTE_PAIRS:
                n_open = segment.count(opener)
                if opener == closer:
                    if n_open % 2:
                        balanced = False
                        break
                elif n_open > segment.count(closer):
                    balanced = False
                    break
            if not balanced:
                continue
            if carried_closer and (end == len(text) or not text[end].isspace()):
                # The sentence continues after the closing quote (e.g. 「…」って or “…” he said),
                # or there is not enough following text yet.
                continue
            return end - 1
        return -1

    def _get_segment_text(self) -> Optional[str]:
        # Combine all current text and process the unsplit portion.
        full_text = "".join(self.tts_text_buff)
        current_text = full_text[self.processed_chars :]  # 从未处理的位置开始

        # Choose a punctuation set based on whether this is the first sentence.
        punctuations_to_use = (
            self.first_sentence_punctuations
            if self.is_first_sentence
            else self.punctuations
        )

        # 取最早的合法句末作为切分点
        first_punct_pos = -1
        for i, ch in enumerate(current_text):
            if ch in punctuations_to_use and not self._is_numeric_separator(
                current_text, i
            ):
                first_punct_pos = i
                break

        cut_pos = -1
        if first_punct_pos != -1:
            cut_pos = self._quote_safe_cut(
                current_text, first_punct_pos, punctuations_to_use
            )
        if cut_pos != -1:
            segment_text_raw = current_text[: cut_pos + 1]
            segment_text = textUtils.get_string_no_punctuation_or_emoji(
                segment_text_raw
            )
            self.processed_chars += len(segment_text_raw)  # Update processed character position

            # After finding the first comma in the first sentence, clear the flag.
            if self.is_first_sentence:
                self.is_first_sentence = False

            return segment_text
        else:
            return None

    def _process_audio_file_stream(
        self, tts_file, callback: Callable[[Any], Any]
    ) -> None:
        """Process audio files and convert them to specified formats

        Args:
            tts_file: Audio File Path
            callback: File processing function
        """
        if tts_file.endswith(".p3"):
            # .p3 内是 16k/60ms Opus 帧
            with open(tts_file, "rb") as f:
                audio_bytes_to_data_stream(
                    f.read(),
                    file_type="p3",
                    is_opus=self.output_is_opus(),
                    callback=callback,
                    sample_rate=self.conn.sample_rate,
                )
        elif not self.output_is_opus():
            self.audio_to_pcm_data_stream(tts_file, callback=callback)
        else:
            self.audio_to_opus_data_stream(tts_file, callback=callback)

        if (
            self.delete_audio_file
            and tts_file is not None
            and os.path.exists(tts_file)
            and tts_file.startswith(self.output_file)
        ):
            os.remove(tts_file)

    def _process_before_stop_play_files(self, sentence_id=None):
        sentence_id = sentence_id or getattr(self, 'current_sentence_id', None)
        if sentence_id is not None and not self.is_turn_active(sentence_id):
            # 过期待播文件一并清掉，否则残留到下一轮会以新轮次 ID 播出
            self.before_stop_play_files.clear()
            return
        for audio_datas, text in self.before_stop_play_files:
            self.tts_audio_queue.put((SentenceType.MIDDLE, audio_datas, text, sentence_id))
        self.before_stop_play_files.clear()
        self.tts_audio_queue.put((SentenceType.LAST, [], None, sentence_id))

    def _process_remaining_text_stream(
        self, opus_handler: Callable[[bytes], None] = None
    ):
        """Handle remaining text and generate voice

        Returns:
            bool: Successfully processed text
        """
        full_text = "".join(self.tts_text_buff)
        remaining_text = full_text[self.processed_chars :]
        if remaining_text:
            segment_text = textUtils.get_string_no_punctuation_or_emoji(remaining_text)
            if segment_text:
                self.to_tts_stream(segment_text, opus_handler=opus_handler)
                self.processed_chars += len(full_text)
                return True
        return False

    def _apply_percentage_params(self, config):
        """By subcategory TTS_PARAM_CONFIG Batch application percentage parameters"""
        for config_key, attr_name, min_val, max_val, base_val, transform in self.TTS_PARAM_CONFIG:
            if config_key in config:
                val = convert_percentage_to_range(config[config_key], min_val, max_val, base_val)
                setattr(self, attr_name, transform(val) if transform else val)

    def _match_stream_text(self, text):
        """Streaming text slider window matching to handle cross-section replacements

        Args:
            text: Text Snippets Entered

        Returns:
            tuple: (Other Organiser, Remaining prefix to match)
        """
        if not self.correct_words or not text:
            return [text] if text else [], ""

        result = []
        pending = self._pending_prefix
        i = 0

        while i < len(text):
            char = text[i]

            # Check whether pending + the current character can match a replacement term.
            test_text = pending + char

            matched = False
            # Check the possible matching replacement terms.
            candidates = self._words_by_first_char.get(pending[0], []) if pending else self._words_by_first_char.get(char, [])
            for key in candidates:
                if test_text == key:
                    # Full match: replace and send.
                    result.append(self.correct_words[key])
                    pending = ""
                    matched = True
                    break
                elif key.startswith(test_text):
                    # This is a replacement-term prefix; wait for more text.
                    pending = test_text
                    matched = True
                    break

            if matched:
                i += 1
                continue

            # No longer term matches, so the pending content can be sent.
            if pending:
                result.append(pending)
                pending = ""

            # Check whether the current character starts a replacement term.
            if char in self._words_by_first_char:
                pending = char
            else:
                result.append(char)

            i += 1

        return result, pending

    def reset_stream_state(self):
        """Reset flow-processing status to clear residual status at start of session"""
        self._pending_prefix = ""
        # Clear any PCM remainder smaller than one frame from the encoder.
        if getattr(self, "opus_encoder", None):
            self.opus_encoder.reset_state()
