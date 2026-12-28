"""Call Device Tool"""
import httpx
from config.logger import setup_logging
from plugins_func.register import register_function, ToolType, ActionResponse, Action
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from core.connection import ConnectionHandler

TAG = __name__
logger = setup_logging()

call_device_function_desc = {
    "type": "function",
    "function": {
        "name": "call_device",
        "description": (
            "Use to establish a voice call between devices."
            "Call this tool when the user expresses one of these intents:\n"
            "1. Initiate a call: when the user says something like “Call XX” or “Help me connect to XX,” set nickname to XX."
            "For example, “Call Zhang San” → nickname=\"Zhang San\"; “Help me connect to Xiao Chen” → nickname=\"Xiao Chen\";\n"
            "2. Answer an incoming call: after the system says “You have an incoming call from XX. Answer it?” and the user says yes or agrees to connect,"
            " set nickname to XX.\n"
            "If the user neither clearly accepts nor clearly rejects, do not call call_device; ask a follow-up question first."
        ),
        "parameters": {
            "type": "object",
            "properties": {
                "nickname": {"type": "string", "description": "The target device's nickname, for example Xiao Chen or Xiao Wong."},
            },
            "required": ["nickname"],
        },
    },
}


async def _request_api(url: str, params: dict, headers: dict):
    async with httpx.AsyncClient(timeout=httpx.Timeout(10.0, connect=3.0)) as client:
        return await client.get(url, params=params, headers=headers)


def _failed_reply(msg: str) -> ActionResponse:
    return ActionResponse(action=Action.RESPONSE, response=msg)


def _is_answering(conn: "ConnectionHandler") -> bool:
    """Check whether listening mode is active (conn.incoming_call is not empty)."""
    return hasattr(conn, 'incoming_call') and conn.incoming_call is not None


@register_function("call_device", call_device_function_desc, ToolType.SYSTEM_CTL)
async def call_device(conn: "ConnectionHandler", nickname: str):
    caller_mac = conn.headers.get("device-id")
    if not caller_mac:
        return _failed_reply("Could not close temporary folder: %sMACAddress")

    api_config = conn.config.get("manager-api", {})
    api_url = api_config.get("url")
    api_secret = api_config.get("secret")
    if not api_url or not api_secret:
        logger.bind(tag=TAG).error("The manager-api configuration is missing.")
        return _failed_reply("Configuration error, please try again later")

    headers = {"Authorization": f"Bearer {api_secret}"}

    # Whether it's a call or a call.
    is_answer = _is_answering(conn)
    params = {"callerMac": caller_mac, "nickname": nickname}
    if is_answer:
        params["answer"] = "true"

    # Query Address Book and Launch Call
    try:
        resp = await _request_api(
            f"{api_url}/device/address-book/call",
            params=params,
            headers=headers,
        )
        result = resp.json()
    except httpx.HTTPError as e:
        logger.bind(tag=TAG).error(f"Call request failed: {e}")
        return _failed_reply("Call failed. Please try again later.")

    if result.get("code") != 0:
        return _failed_reply(result.get("msg", "Call Failed"))

    data = result.get("data", {})
    if data.get("status") == "error":
        return _failed_reply(data.get("message"))

    if is_answer:
        return ActionResponse(action=Action.NONE, response="Successfully answered")
    else:
        conn.calling = True
        return ActionResponse(action=Action.NONE, response=f"Calling {nickname}. Please wait.")
