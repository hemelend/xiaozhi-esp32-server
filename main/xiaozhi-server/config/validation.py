import re


_YOUR_PLACEHOLDER = re.compile(r"your(?:\s+.+|_[a-z0-9_]+)", re.IGNORECASE)


def is_placeholder(value) -> bool:
    """Return whether a configuration value is an empty or recognizable placeholder."""
    if value is None:
        return True
    if not isinstance(value, str):
        return False

    normalized = value.strip()
    return (
        not normalized
        or "你" in normalized
        or _YOUR_PLACEHOLDER.fullmatch(normalized) is not None
        or "your-ip-or-domain" in normalized.casefold()
    )
