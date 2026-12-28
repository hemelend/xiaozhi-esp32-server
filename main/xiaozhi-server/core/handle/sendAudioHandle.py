import json
import time
import asyncio
import opuslib_next
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from core.connection import ConnectionHandler
from core.utils import textUtils
from core.utils.util import audio_to_conn_data
from core.providers.tts.dto.dto import SentenceType
from core.utils.audioRateController import AudioRateController

TAG = __name__
AUDIO_FRAME_DURATION = 60  # Audio frame duration in milliseconds, aligned with Opus encoding at 60 ms per frame.
PRE_BUFFER_COUNT = 2  # Frames sent directly at the start to avoid flow control delaying the first frame.


async def sendAudioMessage(conn: "ConnectionHandler", sentenceType, audios, text, sentence_id=None):
    sentence_id = sentence_id or conn.sentence_id
    # 跳过旧句子残留音频
    if conn.client_abort or sentence_id != conn.sentence_id:
        return

    if conn.tts.tts_audio_first_sentence:
        conn.logger.bind(tag=TAG).info(f"Send the first voice: {text}")
        conn.tts.tts_audio_first_sentence = False

    if sentenceType == SentenceType.FIRST:
        # Queue subsequent messages for the same sentence; send immediately otherwise.
        if (
            hasattr(conn, "audio_rate_controller")
            and conn.audio_rate_controller
            and getattr(conn, "audio_flow_control", {}).get("sentence_id")
            == conn.sentence_id
        ):
            conn.audio_rate_controller.add_message(
                lambda: send_tts_message(conn, "sentence_start", text, sentence_id)
            )
        else:
            # 新句子或流控器未初始化，立即发送
            await send_tts_message(conn, "sentence_start", text, sentence_id)

    if conn.client_abort or sentence_id != conn.sentence_id:
        return
    await sendAudio(conn, audios)
    if conn.client_abort or sentence_id != conn.sentence_id:
        return
    # 发送句子开始消息
    if sentenceType is not SentenceType.MIDDLE:
        conn.logger.bind(tag=TAG).info(f"Send Audio Message: {sentenceType}, {text}")

    # Send the end message if this is the last text.
    # Keep the speaking state active during a call.
    if not conn.calling and sentenceType == SentenceType.LAST:
        await send_tts_message(conn, "stop", None, sentence_id)
        if conn.client_abort or sentence_id != conn.sentence_id:
            return
        if conn.close_after_chat:
            await conn.close()


async def _wait_for_audio_completion(conn: "ConnectionHandler"):
    """
    Wait for the audio queue to empty and for pre-buffered packets to finish playing.

    Args:
        conn: Connection object.
    """
    if hasattr(conn, "audio_rate_controller") and conn.audio_rate_controller:
        rate_controller = conn.audio_rate_controller
        send_delay_ms = conn.config.get("tts_audio_send_delay", 0)
        conn.logger.bind(tag=TAG).debug(
            f"Waiting for audio to be sent. {len(rate_controller.queue)} A bag."
        )
        await rate_controller.queue_empty_event.wait()

        if send_delay_ms > 0:
            # Custom pacing: wait for the last frame to finish playing on the client.
            playback_time = 2 * rate_controller.interval_ms / 1000.0
        else:
            # Default pacing: the first N pre-buffered frames were sent directly, so wait for playback to finish.
            playback_time = (PRE_BUFFER_COUNT + 2) * rate_controller.interval_ms / 1000.0
        await asyncio.sleep(playback_time)

        conn.logger.bind(tag=TAG).debug("Audio dispatch complete.")


async def _send_to_mqtt_gateway(
    conn: "ConnectionHandler", opus_packet, timestamp, sequence
):
    """
    Send an Opus packet with a 16-byte header to mqtt_gateway and cache audio for AEC processing.
    Args:
        conn: Connection object.
        opus_packet: Opus packet.
        timestamp: Timestamp.
        sequence: Sequence number.
    """
    # 启用了服务端AEC时缓存下行PCM作为消除参考
    if conn.client_aec and timestamp > 0:
        if not hasattr(conn, "aec_audio_cache"):
            conn.aec_audio_cache = {}
            conn.aec_audio_cache_time = {}
            conn._send_opus_decoder = opuslib_next.Decoder(16000, 1)
        # Decode Opus to PCM, then cache it.
        pcm_data = conn._send_opus_decoder.decode(bytes(opus_packet), 960)
        conn.aec_audio_cache[timestamp] = bytes(pcm_data)
        conn.aec_audio_cache_time[timestamp] = time.time()

    # Add a 16-byte header to the Opus packet.
    header = bytearray(16)
    header[0] = 1  # type
    header[2:4] = len(opus_packet).to_bytes(2, "big")  # payload length
    header[4:8] = sequence.to_bytes(4, "big")  # sequence
    header[8:12] = timestamp.to_bytes(4, "big")  # Timestamp.
    header[12:16] = len(opus_packet).to_bytes(4, "big")  # Opus length.

    # Send the complete packet, including the header.
    complete_packet = bytes(header) + opus_packet
    await conn.websocket.send(complete_packet)


async def sendAudio(
    conn: "ConnectionHandler", audios, frame_duration=AUDIO_FRAME_DURATION
):
    """
    Send audio packets using AudioRateController for precise rate control.

    Args:
        conn: Connection object.
        audios: A single Opus packet (bytes) or a list of Opus packets.
        frame_duration: Frame duration in milliseconds (defaults to AUDIO_FRAME_DURATION).
    """
    if audios is None or len(audios) == 0:
        return

    send_delay_ms = conn.config.get("tts_audio_send_delay", 0)
    is_single_packet = isinstance(audios, bytes)

    # Initialize or get the RateController.
    rate_controller, flow_control = _get_or_create_rate_controller(
        conn, frame_duration, is_single_packet, send_delay_ms
    )

    # Convert to a list for consistent processing.
    audio_list = [audios] if is_single_packet else audios

    # Send the audio packets.
    await _send_audio_with_rate_control(
        conn, audio_list, rate_controller, flow_control, send_delay_ms
    )


def _get_or_create_rate_controller(
    conn: "ConnectionHandler", frame_duration, is_single_packet, send_delay_ms=0
):
    """
    Get or create the RateController and flow_control.

    Args:
        conn: Connection object.
        frame_duration: Frame duration.
        is_single_packet: Whether to use single-packet mode (True: streaming TTS; False: batch).
        send_delay_ms: Custom send interval in milliseconds.

    Returns:
        (rate_controller, flow_control)
    """
    # Check whether the controller needs to be reset.
    need_reset = False

    if not hasattr(conn, "audio_rate_controller"):
        # The controller does not exist and must be created.
        need_reset = True
    else:
        rate_controller = conn.audio_rate_controller

        # Reset if the background sending task has stopped.
        if (
            not rate_controller.pending_send_task
            or rate_controller.pending_send_task.done()
        ):
            need_reset = True
        # Reset when sentence_id changes.
        elif (
            getattr(conn, "audio_flow_control", {}).get("sentence_id")
            != conn.sentence_id
        ):
            need_reset = True

    if need_reset:
        # Create or get the rate_controller.
        if not hasattr(conn, "audio_rate_controller"):
            conn.audio_rate_controller = AudioRateController(
                frame_duration, send_delay=send_delay_ms
            )
        else:
            conn.audio_rate_controller.reset()

        # Initialize flow_control.
        conn.audio_flow_control = {
            "packet_count": 0,
            "sequence": 0,
            "sentence_id": conn.sentence_id,
        }

        # Start the background sending loop.
        _start_background_sender(
            conn, conn.audio_rate_controller, conn.audio_flow_control
        )

    return conn.audio_rate_controller, conn.audio_flow_control


def _start_background_sender(conn: "ConnectionHandler", rate_controller, flow_control):
    """
    Start the background sending loop.

    Args:
        conn: Connection object.
        rate_controller: Rate controller.
        flow_control: Flow-control state.
    """

    async def send_callback(packet):
        # 检查是否应该中止
        if conn.client_abort or flow_control["sentence_id"] != conn.sentence_id:
            raise asyncio.CancelledError("客户端已中止")

        conn.last_activity_time = time.time() * 1000
        await _do_send_audio(conn, packet, flow_control)

    # Start the background loop with start_sending.
    rate_controller.start_sending(send_callback)


async def _send_audio_with_rate_control(
    conn: "ConnectionHandler", audio_list, rate_controller, flow_control, send_delay_ms
):
    """
    Send audio packets using rate_controller.

    Args:
        conn: Connection object.
        audio_list: List of audio packets.
        rate_controller: Rate controller.
        flow_control: Flow-control state.
        send_delay_ms: Custom send interval in milliseconds.
    """
    for packet in audio_list:
        if conn.client_abort or flow_control["sentence_id"] != conn.sentence_id:
            return

        conn.last_activity_time = time.time() * 1000

        if send_delay_ms > 0:
            # Custom pacing: queue all packets and send them at send_delay (disable pre-buffering).
            rate_controller.add_audio(packet)
        else:
            # Default pacing (60 ms per packet): send the first N pre-buffered packets directly;
            # queue the rest for the background task to send at interval_ms intervals.
            if flow_control["packet_count"] < PRE_BUFFER_COUNT:
                await _do_send_audio(conn, packet, flow_control)
            else:
                rate_controller.add_audio(packet)


async def _do_send_audio(conn: "ConnectionHandler", opus_packet, flow_control):
    """
    Perform the actual audio send.
    """
    if conn.client_abort or flow_control["sentence_id"] != conn.sentence_id:
        return
    packet_index = flow_control.get("packet_count", 0)
    sequence = flow_control.get("sequence", 0)

    if conn.conn_from_mqtt_gateway:
        # Calculate the timestamp based on playback position.
        start_time = time.time()
        timestamp = int(start_time * 1000) % (2**32)
        await _send_to_mqtt_gateway(conn, opus_packet, timestamp, sequence)
    else:
        # Send the Opus packet directly.
        await conn.websocket.send(opus_packet)

    # Update flow-control state.
    flow_control["packet_count"] = packet_index + 1
    flow_control["sequence"] = sequence + 1


async def send_tts_message(conn: "ConnectionHandler", state, text=None, sentence_id=None):
    """发送 TTS 状态消息"""
    if sentence_id is not None and (conn.client_abort or sentence_id != conn.sentence_id):
        return
    if text is None and state == "sentence_start":
        return
    message = {"type": "tts", "state": state, "session_id": conn.session_id}
    if text is not None:
        message["text"] = textUtils.check_emoji(text)

    # TTS playback has finished.
    if state == "stop":
        # Save sentence_id to check later whether this is still the current turn.
        current_sentence_id = conn.sentence_id
        # Play the notification sound.
        tts_notify = conn.config.get("enable_stop_tts_notify", False)
        if tts_notify:
            stop_tts_notify_voice = conn.config.get(
                "stop_tts_notify_voice", "config/assets/tts_notify.mp3"
            )
            audios = await audio_to_conn_data(conn, stop_tts_notify_voice)
            await sendAudio(conn, audios)
        # Wait for all audio packets to be sent.
        await _wait_for_audio_completion(conn)

        # 检查是否是当前轮次
        if current_sentence_id != conn.sentence_id or conn.client_abort:
            return

        # Stop the audio sending loop (only if the rate controller is initialized).
        if hasattr(conn, "audio_rate_controller") and conn.audio_rate_controller:
            conn.audio_rate_controller.stop_sending()
        conn.clearSpeakStatus()

    # Send the message to the client.
    await conn.websocket.send(json.dumps(message))


async def send_stt_message(conn: "ConnectionHandler", text):
    """Send STT Status Message"""
    end_prompt_str = conn.config.get("end_prompt", {}).get("prompt")
    if end_prompt_str and end_prompt_str == text:
        await send_tts_message(conn, "start")
        return

    # Parse JSON and extract the user's actual spoken content.
    display_text = text
    try:
        # Try to parse the JSON.
        if text.strip().startswith("{") and text.strip().endswith("}"):
            parsed_data = json.loads(text)
            if isinstance(parsed_data, dict) and "content" in parsed_data:
                # If the JSON contains speaker information, display only the content.
                display_text = parsed_data["content"]
                # Save speaker information on the connection object.
                if "speaker" in parsed_data:
                    conn.current_speaker = parsed_data["speaker"]
    except (json.JSONDecodeError, TypeError):
        # If the input is not JSON, use the original text directly.
        display_text = text
    stt_text = textUtils.get_string_no_punctuation_or_emoji(display_text)
    await conn.websocket.send(
        json.dumps({"type": "stt", "text": stt_text, "session_id": conn.session_id})
    )
    await send_tts_message(conn, "start")
    # The client enters the speaking state after the start message; synchronize the server state.
    conn.client_is_speaking = True


async def send_display_message(conn: "ConnectionHandler", text):
    """Send a display-only message."""
    message = {
        "type": "stt",
        "text": text,
        "session_id": conn.session_id
    }
    await conn.websocket.send(json.dumps(message))
