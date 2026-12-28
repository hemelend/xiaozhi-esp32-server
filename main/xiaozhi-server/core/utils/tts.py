import os
import re
import sys
import importlib

from config.logger import setup_logging
from core.utils.textUtils import check_emoji

logger = setup_logging()

punctuation_set = {
    "，",
    ",",  # Chinese Comma + English Comma
    "。",
    ".",  # Chinese stop + Period
    "！",
    "!",  # Chinese exclamation mark + English exclamation mark
    "“",
    "”",
    '"',  # Chinese Double Quote + Quoted in English
    "：",
    ":",  # Chinese colon + English colon
    "-",
    "－",  # English Hyphen + Chinese full-angle line
    "、",  # Chinesetown.
    "[",
    "]",  # square brackets
    "【",
    "】",  # Chinese square brackets
    "~",  # Wave
}

def create_instance(class_name, *args, **kwargs):
    # CreateTTSExamples
    if os.path.exists(os.path.join('core', 'providers', 'tts', f'{class_name}.py')):
        lib_name = f'core.providers.tts.{class_name}'
        if lib_name not in sys.modules:
            sys.modules[lib_name] = importlib.import_module(f'{lib_name}')
        return sys.modules[lib_name].TTSProvider(*args, **kwargs)

    raise ValueError(
        f"Unsupported TTS type: {class_name}. Check the configured type name."
    )


class MarkdownCleaner:
    """
    Cover Markdown Cleaning logic: Direct use MarkdownCleaner.clean_markdown(text) Yeah.
    """
    # Formula Character
    NORMAL_FORMULA_CHARS = re.compile(r'[a-zA-Z\\^_{}\+\-\(\)\[\]=]')

    @staticmethod
    def _replace_inline_dollar(m: re.Match) -> str:
        """
        Just catch the whole thing. "$...$":
          - If there are typical formula characters inside => Get off both sides. $
          - Otherwise... (Pure numbers/Currency etc.) => Reservations "$...$"
        """
        content = m.group(1)
        if MarkdownCleaner.NORMAL_FORMULA_CHARS.search(content):
            return content
        else:
            return m.group(0)

    @staticmethod
    def _replace_table_block(match: re.Match) -> str:
        """
        When a complete table block is matched, convert it to spoken text.
        """
        block_text = match.group('table_block')
        lines = block_text.strip('\n').split('\n')

        parsed_table = []
        for line in lines:
            line_stripped = line.strip()
            if re.match(r'^\|\s*[-:]+\s*(\|\s*[-:]+\s*)+\|?$', line_stripped):
                continue
            columns = [col.strip() for col in line_stripped.split('|') if col.strip() != '']
            if columns:
                parsed_table.append(columns)

        if not parsed_table:
            return ""

        headers = parsed_table[0]
        data_rows = parsed_table[1:] if len(parsed_table) > 1 else []

        lines_for_tts = []
        if len(parsed_table) == 1:
            # Just one line.
            only_line_str = ", ".join(parsed_table[0])
            lines_for_tts.append(f"Single-line table: {only_line_str}")
        else:
            lines_for_tts.append(f"Table headers: {', '.join(headers)}")
            for i, row in enumerate(data_rows, start=1):
                row_str_list = []
                for col_index, cell_val in enumerate(row):
                    if col_index < len(headers):
                        row_str_list.append(f"{headers[col_index]} = {cell_val}")
                    else:
                        row_str_list.append(cell_val)
                lines_for_tts.append(f"Row {i}: {', '.join(row_str_list)}")

        return "\n".join(lines_for_tts) + "\n"

    @staticmethod
    def _replace_emphasis(m: re.Match) -> str:
        """* 斜体：内容是 ASCII 词字符/数字/运算符且左侧紧贴 ASCII 词字符时保留标记。

        内容判定区分乘法与强调，左侧判定区分词内与独立强调。
        """
        before = m.string[m.start() - 1] if m.start() > 0 else ""
        if not (before.isascii() and before.isalnum()):
            return m.group(m.re.groups)
        if not re.fullmatch(r"[A-Za-z0-9_+\-*/().\s]+", m.group(1)):
            return m.group(m.re.groups)
        return m.group(0)

    @staticmethod
    def _replace_underscore(m: re.Match) -> str:
        """_ 斜体：词内不生效（CommonMark），任一侧紧贴 ASCII 词字符即保留标记。"""
        before = m.string[m.start() - 1] if m.start() > 0 else ""
        after = m.string[m.end()] if m.end() < len(m.string) else ""
        before_word = before.isascii() and before.isalnum()
        after_word = after.isascii() and after.isalnum()
        if before_word or after_word:
            return m.group(0)
        return m.group(m.re.groups)

    @staticmethod
    def _replace_lone_marker(m: re.Match) -> str:
        """落单的 ** ：左侧是词字符或参数列表分隔符时保留（幂运算/解包），否则剥掉。"""
        before = m.string[m.start() - 1] if m.start() > 0 else ""
        if before and (before.isascii() and before.isalnum() or before in "(,"):
            return m.group(0)
        return ""

    # 预编译所有正则表达式（按执行频率排序）
    # replace_xxx 的静态方法必须定义在此列表之前，列表里统一取 __func__
    REGEXES = [
        (re.compile(r'```.*?```', re.DOTALL), ''),  # 代码块
        (re.compile(r'^#+\s*', re.MULTILINE), ''),  # 标题
        # 粗体
        (re.compile(r'\*\*(?=\S)(.+?)(?<=\S)\*\*'), r'\1'),
        (re.compile(r'__(?=\S)(.+?)(?<=\S)__'), r'\1'),
        # 千分位分组符（1_000_000 -> 1000000），整段数字须独立于标识符
        (re.compile(r'(?<![A-Za-z_])\d+(?:_\d{3})+(?![\dA-Za-z_])'), lambda m: m.group(0).replace("_", "")),
        # 斜体 * 和 _，内容允许内部空白
        (re.compile(r'(?<!\*)\*(?!\*)(?=\S)((?:[^*\s]|[ \t])+?)(?<=\S)\*'), _replace_emphasis.__func__),
        (re.compile(r'(?<!_)_(?!_)(?=\S)((?:[^_\s]|[ \t])+?)(?<=\S)_'), _replace_underscore.__func__),
        (re.compile(r'!\[.*?\]\(.*?\)'), ''),  # 图片
        (re.compile(r'\[(.*?)\]\(.*?\)'), r'\1'),  # 链接
        (re.compile(r'^\s*>+\s*', re.MULTILINE), ''),  # 引用
        (
            re.compile(r'(?P<table_block>(?:^[^\n]*\|[^\n]*\n)+)', re.MULTILINE),
            _replace_table_block.__func__
        ),
        # 列表，排除 ** 形态
        (re.compile(r'^\s*(?!\*\*)[*+-]\s*', re.MULTILINE), '- '),
        # 落单的 **
        (re.compile(r'\*\*'), _replace_lone_marker.__func__),
        (re.compile(r'\$\$.*?\$\$', re.DOTALL), ''),  # 块级公式
        (
            re.compile(r'(?<![A-Za-z0-9])\$([^\n$]+)\$(?![A-Za-z0-9])'),
            _replace_inline_dollar.__func__
        ),
        (re.compile(r'\n{2,}'), '\n'),  # Empty extra lines
    ]

    @staticmethod
    def clean_markdown(text: str) -> str:
        """
        Main entrance method: execute all regulars in sequence, remove or replace Markdown Elements
        """
        for regex, replacement in MarkdownCleaner.REGEXES:
            text = regex.sub(replacement, text)

        # RemoveemojiEmoticons
        text = check_emoji(text)

        # Checks if text is all English and basic punctuals
        if text and all((c.isascii() or c.isspace() or c in punctuation_set) for c in text):
            # Keep original spaces, return directly
            return text

        return text.strip()

def convert_percentage_to_range(percentage, min_val, max_val, base_val=None):
    """
    Percentage(-100~100)Convert value to specified range

    Args:
        percentage: Percentage value (-100 Present. 100)
        min_val: Minimum target range
        max_val: Maximum target range value
        base_val: Base value (optional; defaults to the midpoint of the range).

    Returns:
        Value after conversion
    """
    percentage, min_val, max_val = float(percentage), float(min_val), float(max_val)
    base_val = float(base_val) if base_val is not None else (min_val + max_val) / 2

    if percentage < 0:
        # Negative percentages map linearly from base_val toward min_val.
        result = base_val + (base_val - min_val) * (percentage / 100)
    else:
        # Positive percentages map linearly from base_val toward max_val.
        result = base_val + (max_val - base_val) * (percentage / 100)

    # Ensuring that results are within their reach
    return max(min_val, min(max_val, result))
