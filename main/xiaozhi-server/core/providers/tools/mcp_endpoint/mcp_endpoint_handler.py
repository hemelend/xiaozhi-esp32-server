"""MCPAccess point processor"""

import json
import asyncio
import re
import websockets
from config.logger import setup_logging
from config.validation import is_placeholder
from .mcp_endpoint_client import MCPEndpointClient
from .mcp_speaker import build_mcp_endpoint_tool_payload

TAG = __name__
logger = setup_logging()


async def connect_mcp_endpoint(mcp_endpoint_url: str, conn=None) -> MCPEndpointClient:
    """Connect toMCPAccess points"""
    if not mcp_endpoint_url or is_placeholder(mcp_endpoint_url) or mcp_endpoint_url == "null":
        return None

    try:
        websocket = await websockets.connect(mcp_endpoint_url)

        mcp_client = MCPEndpointClient(conn)
        mcp_client.set_websocket(websocket)

        # Commencing message listening device
        asyncio.create_task(_message_listener(mcp_client))

        # Can not open message
        await send_mcp_endpoint_initialize(mcp_client)

        # Send Initialization Completion Notification
        await send_mcp_endpoint_notification(mcp_client, "notifications/initialized")

        # Get Tool List
        await send_mcp_endpoint_tools_list(mcp_client)

        logger.bind(tag=TAG).info("MCPAccess point connection successful")
        return mcp_client

    except Exception as e:
        logger.bind(tag=TAG).error(f"ConnectionMCPAccess point failed: {e}")
        return None


async def _message_listener(mcp_client: MCPEndpointClient):
    """ListenMCPCan not open message"""
    try:
        async for message in mcp_client.websocket:
            await handle_mcp_endpoint_message(mcp_client, message)
    except websockets.exceptions.ConnectionClosed:
        logger.bind(tag=TAG).info("MCPAccess point connection closed")
    except Exception as e:
        logger.bind(tag=TAG).error(f"MCPAccess point message bug: {e}")
    finally:
        await mcp_client.set_ready(False)


async def handle_mcp_endpoint_message(mcp_client: MCPEndpointClient, message: str):
    """ProcessMCPCan not open message"""
    try:
        payload = json.loads(message)
        logger.bind(tag=TAG).debug(f"Copy that.MCPCan not open message: {payload}")

        if not isinstance(payload, dict):
            logger.bind(tag=TAG).error("MCPAccess point message format error")
            return

        # Handle result
        if "result" in payload:
            result = payload["result"]
            # Secure access to informationID，If forNoneUse0
            msg_id_raw = payload.get("id")
            msg_id = int(msg_id_raw) if msg_id_raw is not None else 0

            # Check for tool call response first
            if msg_id in mcp_client.call_results:
                logger.bind(tag=TAG).debug(
                    f"Received Tool Call Response，ID: {msg_id}, Result: {result}"
                )
                await mcp_client.resolve_call_result(msg_id, result)
                return

            if msg_id == 1:  # mcpInitializeID
                logger.bind(tag=TAG).debug("Copy that.MCPAccess point initialised response")
                if result is not None and isinstance(result, dict):
                    server_info = result.get("serverInfo")
                    if isinstance(server_info, dict):
                        name = server_info.get("name")
                        version = server_info.get("version")
                        logger.bind(tag=TAG).info(
                            f"MCPAccess point server information: name={name}, version={version}"
                        )
                else:
                    logger.bind(tag=TAG).warning(
                        "MCPAccess point initialize response result empty or format error"
                    )
                return

            elif msg_id == 2:  # mcpToolsListID
                logger.bind(tag=TAG).debug("Copy that.MCPAccess point tool list response")
                if (
                    result is not None
                    and isinstance(result, dict)
                    and "tools" in result
                ):
                    tools_data = result["tools"]
                    if not isinstance(tools_data, list):
                        logger.bind(tag=TAG).error("Error Formatting Tool List")
                        return

                    logger.bind(tag=TAG).info(
                        f"MCPNumber of tools supported by access points: {len(tools_data)}"
                    )

                    for i, tool in enumerate(tools_data):
                        if not isinstance(tool, dict):
                            continue

                        name = tool.get("name", "")
                        description = tool.get("description", "")
                        input_schema = {
                            "type": "object",
                            "properties": {},
                            "required": [],
                        }

                        if "inputSchema" in tool and isinstance(
                            tool["inputSchema"], dict
                        ):
                            schema = tool["inputSchema"]
                            input_schema["type"] = schema.get("type", "object")
                            input_schema["properties"] = schema.get("properties", {})
                            input_schema["required"] = [
                                s
                                for s in schema.get("required", [])
                                if isinstance(s, str)
                            ]

                        new_tool = {
                            "name": name,
                            "description": description,
                            "inputSchema": input_schema,
                        }
                        await mcp_client.add_tool(new_tool)
                        logger.bind(tag=TAG).debug(f"MCPAccess Point Tool #{i+1}: {name}")

                    # Replace the name of the tool in all tool descriptions
                    for tool_data in mcp_client.tools.values():
                        if "description" in tool_data:
                            description = tool_data["description"]
                            # Replace through all utility names
                            for (
                                sanitized_name,
                                original_name,
                            ) in mcp_client.name_mapping.items():
                                description = description.replace(
                                    original_name, sanitized_name
                                )
                            tool_data["description"] = description

                    next_cursor = (
                        result.get("nextCursor", "") if result is not None else ""
                    )
                    if next_cursor:
                        logger.bind(tag=TAG).info(
                            f"More tools.，nextCursor: {next_cursor}"
                        )
                        await send_mcp_endpoint_tools_list_continue(
                            mcp_client, next_cursor
                        )
                    else:
                        await mcp_client.set_ready(True)
                        logger.bind(tag=TAG).info(
                            "AllMCPAccess point tool acquired, client ready"
                        )

                        # Refresh tool cache to ensureMCPAccess point tool is included in the list of functions
                        if (
                            hasattr(mcp_client, "conn")
                            and mcp_client.conn
                            and hasattr(mcp_client.conn, "func_handler")
                            and mcp_client.conn.func_handler
                        ):
                            mcp_client.conn.func_handler.tool_manager.refresh_tools()
                            mcp_client.conn.func_handler.current_support_functions()

                        logger.bind(tag=TAG).info(
                            f"MCPAccess point tool acquired, total {len(mcp_client.tools)} A tool"
                        )
                else:
                    logger.bind(tag=TAG).warning(
                        "MCPAccess point list response result empty or format error"
                    )
                return

        # Handle method calls (requests from the endpoint)
        elif "method" in payload:
            method = payload["method"]
            logger.bind(tag=TAG).info(f"Copy that.MCPAccess point request: {method}")

        elif "error" in payload:
            error_data = payload["error"]
            error_msg = error_data.get("message", "Unknown error")
            logger.bind(tag=TAG).error(f"Copy that.MCPError response to access point: {error_msg}")

            # Secure access to informationID，If forNoneUse0
            msg_id_raw = payload.get("id")
            msg_id = int(msg_id_raw) if msg_id_raw is not None else 0

            if msg_id in mcp_client.call_results:
                await mcp_client.reject_call_result(
                    msg_id, Exception(f"MCPAccess point error: {error_msg}")
                )

    except json.JSONDecodeError as e:
        logger.bind(tag=TAG).error(f"MCPCan not open messageJSONParsing failed: {e}")
    except Exception as e:
        logger.bind(tag=TAG).error(f"ProcessMCPError accessing point message: {e}")
        import traceback

        logger.bind(tag=TAG).error(f"Error Details: {traceback.format_exc()}")


async def send_mcp_endpoint_initialize(mcp_client: MCPEndpointClient):
    """SendMCPInitialise Access Point Message"""
    payload = {
        "jsonrpc": "2.0",
        "id": 1,  # mcpInitializeID
        "method": "initialize",
        "params": {
            "protocolVersion": "2024-11-05",
            "capabilities": {
                "roots": {"listChanged": True},
                "sampling": {},
            },
            "clientInfo": {
                "name": "XiaozhiMCPEndpointClient",
                "version": "1.0.0",
            },
        },
    }
    message = json.dumps(payload)
    logger.bind(tag=TAG).info("SendMCPInitialise Access Point Message")
    await mcp_client.send_message(message)


async def send_mcp_endpoint_notification(mcp_client: MCPEndpointClient, method: str):
    """SendMCPAccess point notification message"""
    payload = {
        "jsonrpc": "2.0",
        "method": method,
        "params": {},
    }
    message = json.dumps(payload)
    logger.bind(tag=TAG).debug(f"SendMCPAccess point notification: {method}")
    await mcp_client.send_message(message)


async def send_mcp_endpoint_tools_list(mcp_client: MCPEndpointClient):
    """SendMCPAccess point tool list request"""
    payload = {
        "jsonrpc": "2.0",
        "id": 2,  # mcpToolsListID
        "method": "tools/list",
    }
    message = json.dumps(payload)
    logger.bind(tag=TAG).debug("SendMCPAccess point tool list request")
    await mcp_client.send_message(message)


async def send_mcp_endpoint_tools_list_continue(
    mcp_client: MCPEndpointClient, cursor: str
):
    """Send withcursorYes.MCPAccess point tool list request"""
    payload = {
        "jsonrpc": "2.0",
        "id": 2,  # mcpToolsListID (same ID for continuation)
        "method": "tools/list",
        "params": {"cursor": cursor},
    }
    message = json.dumps(payload)
    logger.bind(tag=TAG).info(f"Send tapecursorYes.MCPAccess point tool list request: {cursor}")
    await mcp_client.send_message(message)


async def call_mcp_endpoint_tool(
    mcp_client: MCPEndpointClient,
    tool_name: str,
    args: str = "{}",
    timeout: int = 30,
    meta: dict = None,
):
    """
    Call specifiedMCPAccess point tool and wait for response
    """
    if not await mcp_client.is_ready():
        raise RuntimeError("MCPAccess point client not ready")

    if not mcp_client.has_tool(tool_name):
        raise ValueError(f"Tools {tool_name} does not exist")

    tool_call_id = await mcp_client.get_next_id()
    result_future = asyncio.Future()
    await mcp_client.register_call_result_future(tool_call_id, result_future)

    # Process parameters
    try:
        if isinstance(args, str):
            # Make sure the string works.JSON
            if not args.strip():
                arguments = {}
            else:
                try:
                    # Try Direct Parsing
                    arguments = json.loads(args)
                except json.JSONDecodeError:
                    # If parsing fails, try to merge multiplesJSONObject
                    try:
                        # Match All with Regular ExpressionJSONObject
                        json_objects = re.findall(r"\{[^{}]*\}", args)
                        if len(json_objects) > 1:
                            # Merge AllJSONObject
                            merged_dict = {}
                            for json_str in json_objects:
                                try:
                                    obj = json.loads(json_str)
                                    if isinstance(obj, dict):
                                        merged_dict.update(obj)
                                except json.JSONDecodeError:
                                    continue
                            if merged_dict:
                                arguments = merged_dict
                            else:
                                raise ValueError(f"Can not parse any validJSONObject: {args}")
                        else:
                            raise ValueError(f"ParametersJSONParsing failed: {args}")
                    except Exception as e:
                        logger.bind(tag=TAG).error(
                            f"ParametersJSONParsing failed: {str(e)}, Original Parameters: {args}"
                        )
                        raise ValueError(f"ParametersJSONParsing failed: {str(e)}")
        elif isinstance(args, dict):
            arguments = args
        else:
            raise ValueError(f"Wrong parameter type, expected string or dictionary, actual type: {type(args)}")

        # Ensure that parameters are dictionary type
        if not isinstance(arguments, dict):
            raise ValueError(f"Parameters must be dictionary type, actual type: {type(arguments)}")

    except Exception as e:
        if not isinstance(e, ValueError):
            raise ValueError(f"Parameter processing failed: {str(e)}")
        raise e

    actual_name = mcp_client.name_mapping.get(tool_name, tool_name)
    payload = build_mcp_endpoint_tool_payload(
        tool_call_id, actual_name, arguments, meta
    )

    message = json.dumps(payload)
    log_suffix = ""
    if meta:
        # 只记是否附带身份及字段名，不输出 speakerId/speakerName 明文
        log_suffix = f"，_meta: 附带身份字段 {list(meta.keys())}"
    logger.bind(tag=TAG).info(
        f"发送MCP接入点工具调用请求: {actual_name}，参数: {json.dumps(arguments, ensure_ascii=False)}{log_suffix}"
    )
    await mcp_client.send_message(message)

    try:
        # Wait for response or timeout
        raw_result = await asyncio.wait_for(result_future, timeout=timeout)
        logger.bind(tag=TAG).info(
            f"MCPAccess Point Tool Call {actual_name} Success. Original results.: {raw_result}"
        )

        if isinstance(raw_result, dict):
            if raw_result.get("isError") is True:
                error_msg = raw_result.get(
                    "error", "Tool called back error but did not provide specific error information"
                )
                raise RuntimeError(f"Tool Call Error: {error_msg}")

            content = raw_result.get("content")
            if isinstance(content, list) and len(content) > 0:
                if isinstance(content[0], dict) and "text" in content[0]:
                    # Return text directly, no moreJSONParsing
                    return content[0]["text"]
        # Convert the result to a string if it is not the desired format
        return str(raw_result)
    except asyncio.TimeoutError:
        await mcp_client.cleanup_call_result(tool_call_id)
        raise TimeoutError("Tool call request timed out")
    except Exception as e:
        await mcp_client.cleanup_call_result(tool_call_id)
        raise e
