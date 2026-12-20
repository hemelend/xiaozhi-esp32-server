import sys
import uuid
import signal
import asyncio
from aioconsole import ainput
from config.settings import load_config
from config.logger import setup_logging
from config.validation import is_placeholder
from core.utils.util import get_local_ip, validate_mcp_endpoint
from core.http_server import SimpleHttpServer
from core.websocket_server import WebSocketServer
from core.utils.util import check_ffmpeg_installed
from core.utils.gc_manager import get_gc_manager
from core.handle.helloHandle import preheat_wakeup_audio_cache

TAG = __name__
logger = setup_logging()


async def wait_for_exit() -> None:
    """
    Wait for Ctrl-C or SIGTERM.

    On Unix, use the event loop's signal handler. On Windows, let
    KeyboardInterrupt propagate to asyncio.run().
    """
    loop = asyncio.get_running_loop()
    stop_event = asyncio.Event()

    if sys.platform != "win32":  # Unix / macOS
        for sig in (signal.SIGINT, signal.SIGTERM):
            loop.add_signal_handler(sig, stop_event.set)
        await stop_event.wait()
    else:
        # On Windows, await a future that never completes so KeyboardInterrupt
        # propagates to asyncio.run, avoiding shutdown hangs caused by lingering threads.
        try:
            await asyncio.Future()
        except KeyboardInterrupt:  # Ctrl‑C
            pass


async def monitor_stdin():
    """Monitor standard input and consume Enter keystrokes."""
    while True:
        await ainput()  # Wait for input asynchronously and consume Enter.


async def main():
    check_ffmpeg_installed()
    config = await load_config()

    # auth_key priority: server.auth_key in the config > manager-api.secret > generated value.
    # auth_key is used for JWT authentication, including vision analysis, OTA token generation,
    # and WebSocket authentication.
    # Get auth_key from the configuration file.
    auth_key = config["server"].get("auth_key", "")

    # Validate auth_key; if invalid, try manager-api.secret.
    if is_placeholder(auth_key):
        auth_key = config.get("manager-api", {}).get("secret", "")
        # Validate the secret; generate a random key if it is invalid.
        if is_placeholder(auth_key):
            auth_key = str(uuid.uuid4().hex)

    config["server"]["auth_key"] = auth_key

    # Start stdin monitoring.
    stdin_task = asyncio.create_task(monitor_stdin())

    # Warm up the wake-word audio encoding cache so the first connection can use it.
    asyncio.create_task(preheat_wakeup_audio_cache())

    # Start the global GC manager (cleanup every five minutes).
    gc_manager = get_gc_manager(interval_seconds=300)
    await gc_manager.start()

    # Start the WebSocket server.
    ws_server = WebSocketServer(config)
    ws_task = asyncio.create_task(ws_server.start())
    # Start the simple HTTP server.
    ota_server = SimpleHttpServer(config)
    ota_task = asyncio.create_task(ota_server.start())

    read_config_from_api = config.get("read_config_from_api", False)
    port = int(config["server"].get("http_port", 8003))
    if not read_config_from_api:
        logger.bind(tag=TAG).info(
            "OTA endpoint:\thttp://{}:{}/xiaozhi/ota/",
            get_local_ip(),
            port,
        )
    logger.bind(tag=TAG).info(
        "Vision analysis endpoint:\thttp://{}:{}/mcp/vision/explain",
        get_local_ip(),
        port,
    )
    mcp_endpoint = config.get("mcp_endpoint", None)
    if mcp_endpoint is not None and not is_placeholder(mcp_endpoint):
        # Validate the MCP endpoint format.
        if validate_mcp_endpoint(mcp_endpoint):
            logger.bind(tag=TAG).info("MCP endpoint:\t{}", mcp_endpoint)
            # Convert the MCP endpoint address to a call endpoint.
            mcp_endpoint = mcp_endpoint.replace("/mcp/", "/call/")
            config["mcp_endpoint"] = mcp_endpoint
        else:
            logger.bind(tag=TAG).error(
                "Invalid MCP endpoint URL. Check the endpoint configuration."
            )
            config["mcp_endpoint"] = "Your MCP endpoint WebSocket URL"

    # Get the WebSocket configuration, using a safe default.
    websocket_port = 8000
    server_config = config.get("server", {})
    if isinstance(server_config, dict):
        websocket_port = int(server_config.get("port", 8000))

    logger.bind(tag=TAG).info(
        "WebSocket address:\tws://{}:{}/xiaozhi/v1/",
        get_local_ip(),
        websocket_port,
    )

    logger.bind(tag=TAG).info(
        "This WebSocket endpoint is for device connections; it cannot be opened in a browser."
    )
    logger.bind(tag=TAG).info(
        "For browser-based WebSocket testing, start the digital-human module and use its interactive page."
    )
    logger.bind(tag=TAG).info(
        "=============================================================\n"
    )

    try:
        await wait_for_exit()          # Block until an exit signal is received.
    except asyncio.CancelledError:
        print("Task cancelled; cleaning up resources...")
    finally:
        # Stop the global GC manager.
        await gc_manager.stop()

        # Cancel all tasks (critical cleanup step).
        stdin_task.cancel()
        ws_task.cancel()
        if ota_task:
            ota_task.cancel()

        # Wait for tasks to terminate (a timeout is required).
        await asyncio.wait(
            [stdin_task, ws_task, ota_task] if ota_task else [stdin_task, ws_task],
            timeout=3.0,
            return_when=asyncio.ALL_COMPLETED,
        )
        print("Server stopped.")


if __name__ == "__main__":
    try:
        asyncio.run(main())
    except KeyboardInterrupt:
        print("Interrupted by user; shutting down.")
