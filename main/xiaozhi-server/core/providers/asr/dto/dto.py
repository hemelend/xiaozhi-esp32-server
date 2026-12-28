from enum import Enum
from typing import Union, Optional


class InterfaceType(Enum):
    # Interface Type
    STREAM = "STREAM"  # Fluent Interface
    NON_STREAM = "NON_STREAM"  # Non-flow interface
    LOCAL = "LOCAL"  # Local services
