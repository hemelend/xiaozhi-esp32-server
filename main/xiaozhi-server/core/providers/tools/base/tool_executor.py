"""Tool Executor Base Class Definition"""

from abc import ABC, abstractmethod
from typing import Dict, Any
from .tool_types import ToolDefinition
from plugins_func.register import ActionResponse


class ToolExecutor(ABC):
    """Tool Executor Abstract Base Category"""

    @abstractmethod
    async def execute(
        self, conn, tool_name: str, arguments: Dict[str, Any], speaker=None
    ) -> ActionResponse:
        """执行工具调用。speaker: 可选的说话人身份快照。"""
        pass

    @abstractmethod
    def get_tools(self) -> Dict[str, ToolDefinition]:
        """Get all tools managed by the handler"""
        pass

    @abstractmethod
    def has_tool(self, tool_name: str) -> bool:
        """Check for specified tools"""
        pass
