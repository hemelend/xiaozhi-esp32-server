from abc import abstractmethod, ABC
from typing import Dict, Any

from core.handle.textMessageType import TextMessageType

TAG = __name__


class TextMessageHandler(ABC):
    """Message Processor Abstract Base Category"""

    @abstractmethod
    async def handle(self, conn, msg_json: Dict[str, Any]) -> None:
        """Abstract Method of Handling Messages"""
        pass

    @property
    @abstractmethod
    def message_type(self) -> TextMessageType:
        """Returns the type of message processed"""
        pass
