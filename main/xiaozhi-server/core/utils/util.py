import re
import os
import json
import copy
import wave
import socket
import sys
import asyncio
import threading
import requests
import subprocess
import numpy as np
import opuslib_next
from config.validation import is_placeholder
from io import BytesIO
from contextlib import contextmanager
from core.utils import p3
from pydub import AudioSegment
from typing import Callable, Any

TAG = __name__


# Work around IDEs (such as Trae CN) inserting placeholder ffmpeg/ffprobe executables
# into PATH. During the call, prepend the Python interpreter's bin directory so
# pydub.utils.which() finds the full versions bundled with the conda environment.
# Restore the original PATH afterward to avoid changing the global environment after import.
# Set XIAOZHI_PYDUB_OVERRIDE_FFMPEG=0 to disable this behavior.
#
# Reference counting and a lock ensure that concurrent threads save and modify PATH
# only on the first entry, then restore it when the reference count returns to zero.
# This prevents mismatched save/restore calls from leaving the bin prefix in PATH and
# prevents concurrent threads from interfering with each other's try/finally blocks.
_ffmpeg_path_lock = threading.Lock()
_ffmpeg_ref_count = 0
_ffmpeg_original_path: str | None = None


@contextmanager
def _ffmpeg_path_override():
    if os.environ.get("XIAOZHI_PYDUB_OVERRIDE_FFMPEG", "1") != "1":
        yield
        return
    bin_dir = os.path.dirname(sys.executable)
    ffprobe = os.path.join(bin_dir, "ffprobe")
    ffmpeg = os.path.join(bin_dir, "ffmpeg")
    if not (os.path.isfile(ffprobe) or os.path.isfile(ffmpeg)):
        yield
        return

    global _ffmpeg_ref_count, _ffmpeg_original_path
    with _ffmpeg_path_lock:
        if _ffmpeg_ref_count == 0:
            _ffmpeg_original_path = os.environ.get("PATH", "")
            os.environ["PATH"] = bin_dir + os.pathsep + _ffmpeg_original_path
        _ffmpeg_ref_count += 1
    try:
        yield
    finally:
        with _ffmpeg_path_lock:
            _ffmpeg_ref_count -= 1
            if _ffmpeg_ref_count == 0 and _ffmpeg_original_path is not None:
                os.environ["PATH"] = _ffmpeg_original_path
                _ffmpeg_original_path = None


# Delegates to util.ffmpeg_path_override; callers can use it with one line after importing util.
ffmpeg_path_override = _ffmpeg_path_override


def get_local_ip():
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        # Connect to Google's DNS servers
        s.connect(("8.8.8.8", 80))
        local_ip = s.getsockname()[0]
        s.close()
        return local_ip
    except Exception as e:
        return "127.0.0.1"


def is_private_ip(ip_addr):
    """
    Check if an IP address is a private IP address (compatible with IPv4 and IPv6).

    @param {string} ip_addr - The IP address to check.
    @return {bool} True if the IP address is private, False otherwise.
    """
    try:
        # Validate IPv4 or IPv6 address format
        if not re.match(
            r"^(\d{1,3}\.){3}\d{1,3}$|^([0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$", ip_addr
        ):
            return False  # Invalid IP address format

        # IPv4 private address ranges
        if "." in ip_addr:  # IPv4 address
            ip_parts = list(map(int, ip_addr.split(".")))
            if ip_parts[0] == 10:
                return True  # 10.0.0.0/8 range
            elif ip_parts[0] == 172 and 16 <= ip_parts[1] <= 31:
                return True  # 172.16.0.0/12 range
            elif ip_parts[0] == 192 and ip_parts[1] == 168:
                return True  # 192.168.0.0/16 range
            elif ip_addr == "127.0.0.1":
                return True  # Loopback address
            elif ip_parts[0] == 169 and ip_parts[1] == 254:
                return True  # Link-local address 169.254.0.0/16
            else:
                return False  # Not a private IPv4 address
        else:  # IPv6 address
            ip_addr = ip_addr.lower()
            if ip_addr.startswith("fc00:") or ip_addr.startswith("fd00:"):
                return True  # Unique Local Addresses (FC00::/7)
            elif ip_addr == "::1":
                return True  # Loopback address
            elif ip_addr.startswith("fe80:"):
                return True  # Link-local unicast addresses (FE80::/10)
            else:
                return False  # Not a private IPv6 address

    except (ValueError, IndexError):
        return False  # IP address format error or insufficient segments


def get_ip_info(ip_addr, logger):
    try:
        # Import the global cache manager.
        from core.utils.cache.manager import cache_manager, CacheType

        # Try the cache first.
        cached_ip_info = cache_manager.get(CacheType.IP_INFO, ip_addr)
        if cached_ip_info is not None:
            return cached_ip_info

        # Call the API on a cache miss.
        if is_private_ip(ip_addr):
            ip_addr = ""
        url = f"https://whois.pconline.com.cn/ipJson.jsp?json=true&ip={ip_addr}"
        resp = requests.get(url, timeout=5).json()
        ip_info = {"city": resp.get("city")}

        # Store the result in the cache.
        cache_manager.set(CacheType.IP_INFO, ip_addr, ip_info)
        return ip_info
    except Exception as e:
        logger.bind(tag=TAG).error(f"Error getting client ip info: {e}")
        return {}


def write_json_file(file_path, data):
    """Write data to a JSON file."""
    with open(file_path, "w", encoding="utf-8") as file:
        json.dump(data, file, ensure_ascii=False, indent=4)


def remove_punctuation_and_length(text):
    # Unicode ranges for full-width and half-width symbols.
    full_width_punctuations = (
        "！＂＃＄％＆＇（）＊＋，－。／：；＜＝＞？＠［＼］＾＿｀｛｜｝～"
    )
    half_width_punctuations = r'!"#$%&\'()*+,-./:;<=>?@[\]^_`{|}~'
    space = " "  # Half-width space.
    full_width_space = "　"  # Full-width space.

    # Remove full-width and half-width symbols and spaces.
    result = "".join(
        [
            char
            for char in text
            if char not in full_width_punctuations
            and char not in half_width_punctuations
            and char not in space
            and char not in full_width_space
        ]
    )

    if result == "Yeah":
        return 0, ""
    return len(result), result


def check_model_key(modelType, modelKey):
    if is_placeholder(modelKey):
        return f"Configure Error: {modelType} Yes. API key Not set,Current value is: {modelKey}"
    return None


def parse_string_to_list(value, separator=";"):
    """
    Convert an input value to a list.
    Args:
        value: Input value; may be None, a string, or a list.
        separator: Separator (defaults to a semicolon).
    Returns:
        list: The processed list.
    """
    if value is None or value == "":
        return []
    elif isinstance(value, str):
        return [item.strip() for item in value.split(separator) if item.strip()]
    elif isinstance(value, list):
        return value
    return []


def check_ffmpeg_installed() -> bool:
    """
    Check whether ffmpeg is correctly installed and executable in the current environment.

    Returns:
        bool: True if ffmpeg is available; otherwise, a ValueError is raised.

    Raises:
        ValueError: Raised with a detailed message if ffmpeg is not installed or dependencies are missing.
    """
    try:
        # Try to run the ffmpeg command.
        result = subprocess.run(
            ["ffmpeg", "-version"],
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            text=True,
            check=True,  # A non-zero exit code raises CalledProcessError.
        )

        output = (result.stdout + result.stderr).lower()
        if "ffmpeg version" in output:
            return True

        # Treat missing version information as an error.
        raise ValueError("Not validated ffmpeg Version Output。")

    except (subprocess.CalledProcessError, FileNotFoundError) as e:
        # Extract the error output.
        stderr_output = ""
        if isinstance(e, subprocess.CalledProcessError):
            stderr_output = (e.stderr or "").strip()
        else:
            stderr_output = str(e).strip()

        # Build the base error message.
        error_msg = [
            "❌ Detected ffmpeg Could not run properly。\n",
            "I suggest you.：",
            "1. Confirm active correctly conda Environment；",
            "2. Check the project installation document and find out how it's working conda Install in the environment ffmpeg。\n",
        ]

        # 🎯 Add a hint for the specific error.
        if "libiconv.so.2" in stderr_output:
            error_msg.append("⚠️ Lack of dependency library found：libiconv.so.2")
            error_msg.append("Solutions: Current conda Implementation in the environment：")
            error_msg.append("   conda install -c conda-forge libiconv\n")
        elif (
            "no such file or directory" in stderr_output
            and "ffmpeg" in stderr_output.lower()
        ):
            error_msg.append("⚠️ System not found ffmpeg Executable。")
            error_msg.append("Solutions: Current conda Implementation in the environment：")
            error_msg.append("   conda install -c conda-forge ffmpeg\n")
        else:
            error_msg.append("Error Details：")
            error_msg.append(stderr_output or "Unknown error。")

        # Raise an exception with detailed information.
        raise ValueError("\n".join(error_msg)) from e


def extract_json_from_string(input_string):
    """Extract the JSON portion from a string."""
    pattern = r"(\{.*\})"
    match = re.search(pattern, input_string, re.DOTALL)  # Add re.DOTALL.
    if match:
        return match.group(1)  # Return the extracted JSON string.
    return None


def audio_to_data_stream(
    audio_file_path, is_opus=True, callback: Callable[[Any], Any] = None, sample_rate=16000, opus_encoder=None
) -> None:
    with _ffmpeg_path_override():
        _audio_to_data_stream_inner(
            audio_file_path, is_opus, callback, sample_rate, opus_encoder
        )


def _audio_to_data_stream_inner(
    audio_file_path, is_opus, callback, sample_rate, opus_encoder
):
    file_type = os.path.splitext(audio_file_path)[1]
    if file_type:
        file_type = file_type.lstrip(".")
    # -nostdin prevents ffmpeg from blocking while waiting for stdin.
    audio = AudioSegment.from_file(
        audio_file_path, format=file_type, parameters=["-nostdin"]
    )
    audio = audio.set_channels(1).set_frame_rate(sample_rate).set_sample_width(2)
    pcm_to_data_stream(audio.raw_data, is_opus, callback, sample_rate, opus_encoder)


async def audio_to_data(
    audio_file_path: str, is_opus: bool = True, use_cache: bool = True
) -> list[bytes]:
    """
    Convert an audio file to a list of Opus/PCM-encoded frames.
    Args:
        audio_file_path: Path to the audio file.
        is_opus: Whether to encode as Opus.
        use_cache: Whether to use the cache.
    """
    from core.utils.cache.manager import cache_manager
    from core.utils.cache.config import CacheType

    # Include mtime in the cache key so overwriting a file invalidates stale cache
    # entries (for example, when regenerating wake-word TTS), preventing outdated audio from playing.
    try:
        mtime = os.path.getmtime(audio_file_path)
        cache_key = f"{audio_file_path}:{mtime}:{is_opus}"
    except OSError:
        cache_key = f"{audio_file_path}:{is_opus}"

    # Try to get the result from the cache.
    if use_cache:
        cached_result = cache_manager.get(CacheType.AUDIO_DATA, cache_key)
        if cached_result is not None:
            return cached_result

    def _sync_audio_to_data():
        # Get the file extension.
        file_type = os.path.splitext(audio_file_path)[1]
        if file_type:
            file_type = file_type.lstrip(".")
        # Read the audio file. The -nostdin option prevents FFmpeg from waiting for stdin and blocking.
        with _ffmpeg_path_override():
            audio = AudioSegment.from_file(
                audio_file_path, format=file_type, parameters=["-nostdin"]
            )

        # Convert to mono, 16 kHz, and 16-bit little-endian encoding to match the encoder.
        audio = audio.set_channels(1).set_frame_rate(16000).set_sample_width(2)

        # Get the raw PCM data (16-bit little-endian).
        raw_data = audio.raw_data

        # Initialize the Opus encoder.
        encoder = opuslib_next.Encoder(16000, 1, opuslib_next.APPLICATION_AUDIO)

        # Encoding parameters.
        frame_duration = 60  # 60ms per frame
        frame_size = int(16000 * frame_duration / 1000)  # 960 samples/frame

        datas = []
        # Process all audio data frame by frame, padding the last frame if needed.
        for i in range(0, len(raw_data), frame_size * 2):  # 16bit=2bytes/sample
            # Get the binary data for the current frame.
            chunk = raw_data[i : i + frame_size * 2]

            # Zero-pad the last frame if it is too short.
            if len(chunk) < frame_size * 2:
                chunk += b"\x00" * (frame_size * 2 - len(chunk))

            if is_opus:
                # Convert to a NumPy array for processing.
                np_frame = np.frombuffer(chunk, dtype=np.int16)
                # Encode the Opus data.
                frame_data = encoder.encode(np_frame.tobytes(), frame_size)
            else:
                frame_data = chunk if isinstance(chunk, bytes) else bytes(chunk)

            datas.append(frame_data)

        return datas

    loop = asyncio.get_running_loop()
    # Run the synchronous audio-processing operation in a separate thread.
    result = await loop.run_in_executor(None, _sync_audio_to_data)

    # Cache the result using the configured TTL (10 minutes).
    if use_cache:
        cache_manager.set(CacheType.AUDIO_DATA, cache_key, result)

    return result


def audio_bytes_to_data_stream(
    audio_bytes, file_type, is_opus, callback: Callable[[Any], Any], sample_rate=16000, opus_encoder=None
) -> None:
    """
    Convert audio binary data directly to Opus/PCM; supports WAV, MP3, and p3.
    """
    if file_type == "p3":
        # Decode p3 directly.
        return p3.decode_opus_from_bytes_stream(audio_bytes, callback)
    else:
        # Use pydub for other formats.
        with _ffmpeg_path_override():
            audio = AudioSegment.from_file(
                BytesIO(audio_bytes), format=file_type, parameters=["-nostdin"]
            )
        audio = audio.set_channels(1).set_frame_rate(sample_rate).set_sample_width(2)
        raw_data = audio.raw_data
        pcm_to_data_stream(raw_data, is_opus, callback, sample_rate, opus_encoder)


def pcm_to_data_stream(raw_data, is_opus=True, callback: Callable[[Any], Any] = None, sample_rate=16000, opus_encoder=None):
    """
    Stream-encode PCM data as Opus or output it directly as PCM.

    Args:
        raw_data: Raw PCM data.
        is_opus: Whether to encode as Opus.
        callback: Callback function.
        sample_rate: Sample rate.
        opus_encoder: OpusEncoderUtils instance (recommended to preserve encoder state).
    """
    using_temp_encoder = False
    if is_opus and opus_encoder is None:
        encoder = opuslib_next.Encoder(sample_rate, 1, opuslib_next.APPLICATION_AUDIO)
        using_temp_encoder = True

    # Encoding parameters.
    frame_duration = 60  # 60ms per frame
    frame_size = int(sample_rate * frame_duration / 1000)  # samples/frame

    # Process all audio data frame by frame, padding the last frame if needed.
    for i in range(0, len(raw_data), frame_size * 2):  # 16bit=2bytes/sample
        # Get the binary data for the current frame.
        chunk = raw_data[i : i + frame_size * 2]

        # Zero-pad the last frame if it is too short.
        if len(chunk) < frame_size * 2:
            chunk += b"\x00" * (frame_size * 2 - len(chunk))

        if is_opus:
            if using_temp_encoder:
                # Use a temporary encoder (only for standalone audio).
                np_frame = np.frombuffer(chunk, dtype=np.int16)
                frame_data = encoder.encode(np_frame.tobytes(), frame_size)
                callback(frame_data)
            else:
                # Use the external encoder for streaming TTS to preserve state.
                is_last = (i + frame_size * 2 >= len(raw_data))
                opus_encoder.encode_pcm_to_opus_stream(chunk, end_of_stream=is_last, callback=callback)
        else:
            # In PCM mode, output the data directly.
            frame_data = chunk if isinstance(chunk, bytes) else bytes(chunk)
            callback(frame_data)


def opus_datas_to_wav_bytes(opus_datas, sample_rate=16000, channels=1):
    """
    Decode a list of Opus frames into a WAV byte stream.
    """
    decoder = opuslib_next.Decoder(sample_rate, channels)
    try:
        pcm_datas = []

        frame_duration = 60  # ms
        frame_size = int(sample_rate * frame_duration / 1000)  # 960

        for opus_frame in opus_datas:
            # Decode to PCM (returns bytes, 2 bytes per sample).
            pcm = decoder.decode(opus_frame, frame_size)
            pcm_datas.append(pcm)

        pcm_bytes = b"".join(pcm_datas)

        # Write to the WAV byte stream.
        wav_buffer = BytesIO()
        with wave.open(wav_buffer, "wb") as wf:
            wf.setnchannels(channels)
            wf.setsampwidth(2)  # 16bit
            wf.setframerate(sample_rate)
            wf.writeframes(pcm_bytes)
        return wav_buffer.getvalue()
    finally:
        if decoder is not None:
            try:
                del decoder
            except Exception:
                pass


def audio_file_to_wav_bytes(audio_file_path, sample_rate=16000):
    """Convert an audio file directly to a WAV byte stream at the target sample rate, without lossy Opus encoding."""
    file_type = os.path.splitext(audio_file_path)[1]
    if file_type:
        file_type = file_type.lstrip(".")
    with _ffmpeg_path_override():
        audio = AudioSegment.from_file(
            audio_file_path, format=file_type, parameters=["-nostdin"]
        )
    audio = audio.set_channels(1).set_frame_rate(sample_rate).set_sample_width(2)
    buffer = BytesIO()
    audio.export(buffer, format="wav")
    return buffer.getvalue()


def check_vad_update(before_config, new_config):
    if (
        new_config.get("selected_module") is None
        or new_config["selected_module"].get("VAD") is None
    ):
        return False
    update_vad = False
    current_vad_module = before_config["selected_module"]["VAD"]
    new_vad_module = new_config["selected_module"]["VAD"]
    current_vad_type = (
        current_vad_module
        if "type" not in before_config["VAD"][current_vad_module]
        else before_config["VAD"][current_vad_module]["type"]
    )
    new_vad_type = (
        new_vad_module
        if "type" not in new_config["VAD"][new_vad_module]
        else new_config["VAD"][new_vad_module]["type"]
    )
    update_vad = current_vad_type != new_vad_type
    return update_vad


def check_asr_update(before_config, new_config):
    if (
        new_config.get("selected_module") is None
        or new_config["selected_module"].get("ASR") is None
    ):
        return False
    update_asr = False
    current_asr_module = before_config["selected_module"]["ASR"]
    new_asr_module = new_config["selected_module"]["ASR"]

    # Update this if the module name changes.
    if current_asr_module != new_asr_module:
        return True

    # If the module names match, compare the types as well.
    current_asr_type = (
        current_asr_module
        if "type" not in before_config["ASR"][current_asr_module]
        else before_config["ASR"][current_asr_module]["type"]
    )
    new_asr_type = (
        new_asr_module
        if "type" not in new_config["ASR"][new_asr_module]
        else new_config["ASR"][new_asr_module]["type"]
    )
    update_asr = current_asr_type != new_asr_type
    return update_asr


def filter_sensitive_info(config: dict) -> dict:
    """
    Filter sensitive information from the configuration.
    Args:
        config: Original configuration dictionary.
    Returns:
        Filtered configuration dictionary.
    """
    sensitive_keys = [
        "api_key",
        "personal_access_token",
        "access_token",
        "token",
        "secret",
        "access_key_secret",
        "secret_key",
    ]

    def _filter_dict(d: dict) -> dict:
        filtered = {}
        for k, v in d.items():
            if any(sensitive in k.lower() for sensitive in sensitive_keys):
                filtered[k] = "***"
            elif isinstance(v, dict):
                filtered[k] = _filter_dict(v)
            elif isinstance(v, list):
                filtered[k] = [_filter_dict(i) if isinstance(i, dict) else i for i in v]
            elif isinstance(v, str):
                try:
                    json_data = json.loads(v)
                    if isinstance(json_data, dict):
                        filtered[k] = json.dumps(
                            _filter_dict(json_data), ensure_ascii=False
                        )
                    else:
                        filtered[k] = v
                except (json.JSONDecodeError, TypeError):
                    filtered[k] = v
            else:
                filtered[k] = v
        return filtered

    return _filter_dict(copy.deepcopy(config))


def get_vision_url(config: dict) -> str:
    """Get the vision URL.

    Args:
        config: Configuration dictionary.

    Returns:
        str: vision URL
    """
    server_config = config["server"]
    vision_explain = server_config.get("vision_explain", "")
    if "Yours." in vision_explain:
        local_ip = get_local_ip()
        port = int(server_config.get("http_port", 8003))
        vision_explain = f"http://{local_ip}:{port}/mcp/vision/explain"
    return vision_explain


def is_valid_image_file(file_data: bytes) -> bool:
    """
    Check whether the file data is in a valid image format.

    Args:
        file_data: Binary file data.

    Returns:
        bool: True if the image format is valid; otherwise, False.
    """
    # Magic numbers (file headers) for common image formats.
    image_signatures = {
        b"\xff\xd8\xff": "JPEG",
        b"\x89PNG\r\n\x1a\n": "PNG",
        b"GIF87a": "GIF",
        b"GIF89a": "GIF",
        b"BM": "BMP",
        b"II*\x00": "TIFF",
        b"MM\x00*": "TIFF",
        b"RIFF": "WEBP",
    }

    # Check whether the file header matches a known image format.
    for signature in image_signatures:
        if file_data.startswith(signature):
            return True

    return False


def sanitize_tool_name(name: str) -> str:
    """Sanitize tool names for OpenAI compatibility."""
    # Allow Chinese and English letters, digits, underscores, and hyphens.
    return re.sub(r"[^a-zA-Z0-9_\-\u4e00-\u9fff]", "_", name)


def validate_mcp_endpoint(mcp_endpoint: str) -> bool:
    """
    Validate the MCP endpoint format.

    Args:
        mcp_endpoint: MCP endpoint string.

    Returns:
        bool: Whether the endpoint is valid.
    """
    # 1. Check whether it starts with ws.
    if not mcp_endpoint.startswith("ws"):
        return False

    # 2. Check whether it contains the terms key and call.
    if "key" in mcp_endpoint.lower() or "call" in mcp_endpoint.lower():
        return False

    # 3. Check whether it contains /mcp/.
    if "/mcp/" not in mcp_endpoint:
        return False

    return True

def get_system_error_response(config: dict) -> str:
    """Get the response for a system error.

    Args:
        config: Configuration dictionary.

    Returns:
        str: Response to a system error.
    """
    return config.get("system_error_response", "Master, Ji-ji is a little busy right now. We'll try again later.。")