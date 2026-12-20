import time
import json
import uuid
import random
import asyncio
from typing import TYPE_CHECKING
from config.logger import setup_logging

if TYPE_CHECKING:
    from core.connection import ConnectionHandler
from core.utils.dialogue import Message
from core.utils.util import audio_to_data, audio_file_to_wav_bytes
from core.providers.tts.dto.dto import SentenceType
from core.utils.wakeup_word import WakeupWordsConfig
from core.handle.sendAudioHandle import sendAudioMessage, send_tts_message
from core.utils.util import remove_punctuation_and_length, opus_datas_to_wav_bytes
from core.providers.tools.device_mcp import (
    MCPClient,
    send_mcp_initialize_message,
    send_mcp_tools_list_request,
)

TAG = __name__
_wakeup_logger = setup_logging()

WAKEUP_CONFIG = {
    "refresh_time": 10,
    "responses": [
        "I've always been here.。",
        "I'm here.。",
        "Please tell me。",
        "Please, I'm listening.。",
        "Please speak. I'm ready.。",
        "Please give me your instructions.。",
        "I'm listening. Go ahead.。",
        "May I help you?？",
        "I'm here, waiting for your instructions.。",
    ],
}

# Create the global wake-word configuration manager.
wakeup_words_config = WakeupWordsConfig()

# Lock to prevent concurrent calls to wakeupWordsResponse.
_wakeup_response_lock = asyncio.Lock()


async def handleHelloMessage(conn: "ConnectionHandler", msg_json):
    """Handle a hello message."""
    audio_params = msg_json.get("audio_params")
    if audio_params:
        format = audio_params.get("format")
        conn.logger.bind(tag=TAG).debug(f"Client Audio Formatting: {format}")
        conn.audio_format = format
        conn.welcome_msg["audio_params"] = audio_params
    features = msg_json.get("features")
    if features:
        conn.logger.bind(tag=TAG).debug(f"Client Identity: {features}")
        conn.features = features
        if features.get("mcp"):
            conn.logger.bind(tag=TAG).debug("Client supportMCP")
            conn.mcp_client = MCPClient()
        if features.get("aec"):
            conn.logger.bind(tag=TAG).debug("Client enabled service providerAEC")
            conn.client_aec = True

    await conn.websocket.send(json.dumps(conn.welcome_msg))

    # The device waits for the server hello before processing MCP messages.
    if features and features.get("mcp"):
        asyncio.create_task(send_mcp_initialize_message(conn))
        # Send tools/list concurrently so its frame reaches the client before the audio stream.
        asyncio.create_task(send_mcp_tools_list_request(conn))


async def checkWakeupWords(conn: "ConnectionHandler", text):
    enable_wakeup_words_response_cache = conn.config[
        "enable_wakeup_words_response_cache"
    ]

    # Wait up to three seconds for TTS initialization.
    start_time = time.time()
    while time.time() - start_time < 3:
        if conn.tts:
            break
        await asyncio.sleep(0.1)
    else:
        return False

    if not enable_wakeup_words_response_cache:
        return False

    _, filtered_text = remove_punctuation_and_length(text)
    if filtered_text not in conn.config.get("wakeup_words"):
        return False

    conn.just_woken_up = True
    await send_tts_message(conn, "start")

    # Get the current voice.
    voice = getattr(conn.tts, "voice", "default")
    if not voice:
        voice = "default"

    # Get the wake-word response configuration.
    response = wakeup_words_config.get_wakeup_response(voice)
    if not response or not response.get("file_path"):
        response = {
            "voice": "default",
            "file_path": "config/assets/wakeup_words_short.wav",
            "time": 0,
            "text": "I'm here.！",
        }

    # Get the audio data.
    opus_packets = await audio_to_data(response.get("file_path"), use_cache=True)
    # Play the wake-word response.
    conn.client_abort = False

    # Treat the wake-word response as a new session and generate a sentence_id
    # to ensure the flow controller is reset.
    conn.sentence_id = str(uuid.uuid4().hex)

    # Add the response to the conversation.
    conn.dialogue.put(Message(role="assistant", content=response.get("text")))
    conn.logger.bind(tag=TAG).info(f"Play a wake-up call: {response.get('text')}")

    await sendAudioMessage(conn, SentenceType.FIRST, opus_packets, response.get("text"))
    asyncio.create_task(_finish_wakeup_reply(conn))

    # Check whether the wake-word response needs updating.
    if time.time() - response.get("time", 0) > WAKEUP_CONFIG["refresh_time"]:
        if not _wakeup_response_lock.locked():
            asyncio.create_task(wakeupWordsResponse(conn))
    return True


async def _finish_wakeup_reply(conn: "ConnectionHandler"):
    """We'll do it when it's clear. stop（Time series: All audio frames→stop），Do not block the receiving cycle during this period"""
    try:
        await sendAudioMessage(conn, SentenceType.LAST, [], None)
    except asyncio.CancelledError:
        raise
    except Exception as e:
        conn.logger.bind(tag=TAG).error(f"Failed to wake up word: {e}")


async def wakeupWordsResponse(conn: "ConnectionHandler"):
    if not conn.tts:
        return

    try:
        # Try to acquire the lock; return if it is unavailable.
        if not await _wakeup_response_lock.acquire():
            return

        # Choose a random response from the predefined list.
        result = random.choice(WAKEUP_CONFIG["responses"])
        if not result or len(result) == 0:
            return

        # Generate TTS audio.
        tts_result = await asyncio.to_thread(conn.tts.to_tts, result)
        if not tts_result:
            return

        # Get the current voice.
        voice = getattr(conn.tts, "voice", "default")

        # TTS audio is retained as a file path rather than Opus frames; convert directly
        # to WAV at the target sample rate to avoid a lossy Opus round trip.
        if isinstance(tts_result, str):
            wav_bytes = await asyncio.to_thread(
                audio_file_to_wav_bytes, tts_result, conn.sample_rate
            )
        else:
            wav_bytes = opus_datas_to_wav_bytes(tts_result, sample_rate=conn.sample_rate)
        file_path = wakeup_words_config.generate_file_path(voice)
        with open(file_path, "wb") as f:
            f.write(wav_bytes)
        # Update the configuration.
        wakeup_words_config.update_wakeup_response(voice, file_path, result)
        # Overwriting the file changes its mtime and invalidates the old cache. Encode
        # the new file now so the next wake-up hits the cache without delaying its response.
        await audio_to_data(file_path, use_cache=True)
    finally:
        # Ensure the lock is released in all cases.
        if _wakeup_response_lock.locked():
            _wakeup_response_lock.release()


async def preheat_wakeup_audio_cache():
    """Warm the wake-word audio encoding cache at process startup.

    Precompute the Opus encoding for wakeup_words/{voice}.wav and store it in the
    global cache. Subsequent connections can use the cached result, avoiding the
    several-hundred-millisecond WAV-to-PCM-to-Opus conversion.
    """
    # TTS is not initialized at startup, so conn.tts.voice is unavailable; warm the
    # cache using a list of common fallback voices.
    preheat_voices = ["default", "female-shaonv", "male-qn-jingying"]
    fallback_path = "config/assets/wakeup_words_short.wav"
    for voice in preheat_voices:
        file_path = fallback_path
        try:
            response = wakeup_words_config.get_wakeup_response(voice)
            if response and response.get("file_path"):
                file_path = response["file_path"]
            await audio_to_data(file_path, use_cache=True)
        except Exception as e:
            _wakeup_logger.bind(tag=TAG).warning(
                f"Preheat voice={voice} Failed: {e}"
            )
