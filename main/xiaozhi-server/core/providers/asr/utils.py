import re
from config.logger import setup_logging

TAG = __name__
logger = setup_logging()

EMOTION_EMOJI_MAP = {
    "HAPPY": "🙂",
    "SAD": "😔",
    "ANGRY": "😡",
    "NEUTRAL": "😶",
    "FEARFUL": "😰",
    "DISGUSTED": "🤢",
    "SURPRISED": "😲",
    "EMO_UNKNOWN": "😶",  # Unknown emotion default neutral expression
}
# EVENT_EMOJI_MAP = {
#     "<|BGM|>": "🎼",
#     "<|Speech|>": "",
#     "<|Applause|>": "👏",
#     "<|Laughter|>": "😀",
#     "<|Cry|>": "😭",
#     "<|Sneeze|>": "🤧",
#     "<|Breath|>": "",
#     "<|Cough|>": "🤧",
# }

def lang_tag_filter(text: str) -> dict:
    """
    Parsing FunASR Identify results, extract labels and plain text content in order

    Args:
        text: ASR Recognized original text, possibly containing multiple labels

    Returns:
        dict: {"language": "zh", "emotion": "SAD", "emoji": "😔", "content": "Hello."} If there are labels，
              {"content": "Plain Text"} If no tag

    Examples:
        FunASR Output Format：<|Languages|><|Emotion.|><|Events|><|Other Options|>Original
        >>> lang_tag_filter("<|zh|><|SAD|><|Speech|><|withitn|>Hello, test.。")
        {"language": "zh", "emotion": "SAD", "emoji": "😔", "content": "Hello, test.。"}
        >>> lang_tag_filter("<|en|><|HAPPY|><|Speech|><|withitn|>Hello hello.")
        {"language": "en", "emotion": "HAPPY", "emoji": "🙂", "content": "Hello hello."}
        >>> lang_tag_filter("plain text")
        {"content": "plain text"}
    """
    # Extract all labels (in order)）
    tag_pattern = r"<\|([^|]+)\|>"
    all_tags = re.findall(tag_pattern, text)

    # Remove All <|...|> Format labels, get plain text
    clean_text = re.sub(tag_pattern, "", text).strip()
    # SenseVoice In Japanese, etc., occasionally output spaces by word (e.g.)「Today の こと を」），Remove spaces between Chinese characters；
    # Korean, English wordspaces are not affected
    clean_text = re.sub(
        r"(?<=[\u3000-\u303f\u3040-\u30ff\u4e00-\u9fff\uff01-\uff60])\s+"
        r"(?=[\u3000-\u303f\u3040-\u30ff\u4e00-\u9fff\uff01-\uff60])",
        "",
        clean_text,
    )

    # Keeps the structure of the return consistent and avoids calls that misread the plain text as a dictionary access。
    if not all_tags:
        return {"content": clean_text}

    # According to FunASR , and return dict
    language = all_tags[0] if len(all_tags) > 0 else "zh"
    emotion = all_tags[1] if len(all_tags) > 1 else "NEUTRAL"
    # event = all_tags[2] if len(all_tags) > 2 else "Speech"  # Organisation

    result = {
        "content": clean_text,
        "language": language,
        "emotion": emotion,
        # "event": event,
    }

    # Add emoji Map
    if emotion in EMOTION_EMOJI_MAP:
        result["emotion"] = EMOTION_EMOJI_MAP[emotion]
    # Organisation
    # if event in EVENT_EMOJI_MAP:
    #     result["event"] = EVENT_EMOJI_MAP[event]

    return result
