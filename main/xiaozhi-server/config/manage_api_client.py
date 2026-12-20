import os
import base64
import asyncio
import functools
import threading
import traceback
from typing import Optional, Dict

import httpx

from config.validation import is_placeholder

TAG = __name__

# _retry_wait polling interval: safe_close completes within about 100 ms, with negligible polling overhead.
_RETRY_WAIT_SLICE = 0.1


class DeviceNotFoundException(Exception):
    pass


class DeviceBindException(Exception):
    def __init__(self, bind_code):
        self.bind_code = bind_code
        super().__init__(f"Device binding abnormal.: {bind_code}")


class ManageApiShutdownError(Exception):
    """Raised when safe_close interrupts a retry wait; __cause__ retains the last failure."""


class ManageApiClient:
    _instance = None
    _instance_lock = threading.Lock()  # Protect reads and writes to _instance and _closed.
    _secret = None
    _closed = False  # Set to True by safe_close(); no new connections are created afterward.

    def __new__(cls, config):
        """Ensure a globally unique instance and accept configuration parameters."""
        with cls._instance_lock:
            if cls._instance is None:
                cls._instance = super().__new__(cls)
                cls._init_client(config)
            return cls._instance

    @classmethod
    def _init_client(cls, config):
        """Initialize configuration (the client is created lazily)."""
        cls.config = config.get("manager-api")

        if not cls.config:
            raise Exception("The manager-api configuration is missing.")

        if not cls.config.get("url") or not cls.config.get("secret"):
            raise Exception("Configure both manager-api.url and manager-api.secret.")

        if is_placeholder(cls.config.get("secret")):
            raise Exception("Set a valid value for manager-api.secret.")

        cls._secret = cls.config.get("secret")
        cls.max_retries = cls.config.get("max_retries", 6)  # Maximum number of retries.
        cls.retry_delay = cls.config.get("retry_delay", 10)  # Initial retry delay (seconds).
        # Defer creating AsyncClient until it is actually needed.
        cls._closed = False

    @classmethod
    def _build_client(cls) -> httpx.AsyncClient:
        """Build an AsyncClient dedicated to a single business request (including retries).

        Constraint: the caller must close it with ``async with`` in the same event loop.
        Do not cache it across requests; construct it outside the lock to avoid blocking
        the event loop while requests are made concurrently.
        """
        with cls._instance_lock:
            if cls._closed:
                raise Exception("ManageApiClientClosed, no newHTTPClient")
            base_url = cls.config.get("url")
            secret = cls._secret
            timeout = cls.config.get("timeout", 30)
        return httpx.AsyncClient(
            base_url=base_url,
            headers={
                "User-Agent": f"PythonClient/2.0 (PID:{os.getpid()})",
                "Accept": "application/json",
                "Authorization": "Bearer " + secret,
            },
            timeout=timeout,
            # Reuse connections only within this request. Set keepalive_expiry based on
            # retry_delay so pooled connections do not expire while waiting to retry.
            limits=httpx.Limits(
                max_keepalive_connections=1,
                keepalive_expiry=max(30, cls.retry_delay + 5),
            ),
            trust_env=False,
            # Create a new context for verify=True: httpcore mutates the passed context
            # in place without a lock, which can race during concurrent handshakes.
            verify=True,
        )

    @classmethod
    async def _async_request(
        cls, client: httpx.AsyncClient, method: str, endpoint: str, **kwargs
    ) -> Dict:
        """Send one request with the given client and release the response to the pool after reading it."""
        endpoint = endpoint.lstrip("/")
        response = None
        try:
            response = await client.request(method, endpoint, **kwargs)
            response.raise_for_status()
            result = response.json()
            if result.get("code") == 10041:
                raise DeviceNotFoundException(result.get("msg"))
            elif result.get("code") == 10042:
                raise DeviceBindException(result.get("msg"))
            elif result.get("code") != 0:
                raise Exception(f"APIReturn error: {result.get('msg', 'Unknown error')}")
            return result.get("data")
        finally:
            if response is not None:
                try:
                    await response.aclose()
                except Exception:
                    # Suppress close errors so they do not mask business errors or affect retry decisions.
                    pass

    @classmethod
    def _should_retry(cls, exception: Exception) -> bool:
        """Determine whether an exception should be retried."""
        # Network connection errors.
        if isinstance(
            exception, (httpx.ConnectError, httpx.TimeoutException, httpx.NetworkError)
        ):
            return True

        # Retry only the RPE "without sending a response" variant, which indicates
        # the response has not started and retrying is safe. A truncated-response
        # variant may have processed the request already; if its wording changes,
        # fall back to not retrying.
        if isinstance(exception, httpx.RemoteProtocolError):
            return "without sending a response" in str(exception)

        # HTTP status errors.
        if isinstance(exception, httpx.HTTPStatusError):
            status_code = exception.response.status_code
            return status_code in [408, 429, 500, 502, 503, 504]

        return False

    @classmethod
    async def _retry_wait(cls):
        """Retry wait that safe_close() can interrupt (polls _closed in 100 ms intervals).

        Do not sleep for the entire retry_delay at once; shutdown would otherwise wait
        for the full retry period.
        """
        remaining = cls.retry_delay
        while remaining > 0 and not cls._closed:
            step = min(_RETRY_WAIT_SLICE, remaining)
            await asyncio.sleep(step)
            remaining -= step

    @classmethod
    async def _execute_async_request(cls, method: str, endpoint: str, **kwargs) -> Dict:
        """Execute a business request with retries.

        Construct the client once for the entire retry sequence and close it afterward
        with ``async with``. safe_close does not cancel an in-progress attempt; it only
        interrupts the retry wait (raising ManageApiShutdownError).
        """
        client = cls._build_client()
        async with client:
            retry_count = 0

            while retry_count <= cls.max_retries:
                try:
                    # Perform the asynchronous request.
                    return await cls._async_request(client, method, endpoint, **kwargs)
                except Exception as e:
                    # Determine whether the request should be retried.
                    if retry_count < cls.max_retries and cls._should_retry(e):
                        retry_count += 1
                        print(
                            f"{method} {endpoint} Step request failed. {cls.retry_delay:.1f} In seconds. {retry_count} Try again"
                        )
                        await cls._retry_wait()
                        if cls._closed:
                            # Keep shutdown distinguishable: a bare raise would look like
                            # a network failure and hide the service shutdown signal.
                            raise ManageApiShutdownError(
                                f"safe_close Interrupted retry waiting: {e}") from e
                        continue
                    else:
                        # Do not retry; raise the exception directly.
                        raise

    @classmethod
    def _get_instance(cls) -> Optional["ManageApiClient"]:
        """Thread-safely retrieve a reference to the singleton instance.

        The caller must retain the returned local reference and must not reread _instance
        after a null check (which would create a TOCTOU window).
        """
        with cls._instance_lock:
            return cls._instance

    @classmethod
    def safe_close(cls):
        """Close the request entry point; in-flight requests release clients in their own event loops.

        Requests already in progress are not cancelled; retry waits are interrupted and
        remaining retries are skipped (see _retry_wait).
        """
        with cls._instance_lock:
            cls._closed = True
            cls._instance = None


def api_guard(error_msg: str = None, raise_when_closed: bool = False):
    """Decorator that retrieves the singleton, checks for absence, and handles errors consistently.

    - Retrieve a local instance reference once via _get_instance() and pass it as the
      decorated function's first argument, avoiding a TOCTOU race with safe_close().
    - If the instance is uninitialized or closed, raise a clear exception when
      raise_when_closed=True (for startup functions); otherwise return None silently
      (for background-thread functions).
    - If error_msg is provided, catch request errors, log them, and return None.
      Otherwise, let exceptions propagate for the caller to handle.
    """

    def decorator(func):
        @functools.wraps(func)
        async def wrapper(*args, **kwargs):
            instance = ManageApiClient._get_instance()
            if instance is None:
                if raise_when_closed:
                    raise Exception("ManageApiClientNot initialized or closed")
                return None
            if error_msg is None:
                return await func(instance, *args, **kwargs)
            try:
                return await func(instance, *args, **kwargs)
            except Exception as e:
                # Print full tracebacks for httpx and parsing errors; print only the
                # message for business errors, which already include context and would
                # otherwise produce noisy, repetitive tracebacks.
                if isinstance(e, (httpx.HTTPError, ValueError)):
                    print(f"{error_msg}: {e}\n{traceback.format_exc()}")
                else:
                    print(f"{error_msg}: {e}")
                return None

        return wrapper

    return decorator


@api_guard(raise_when_closed=True)
async def get_server_config(instance) -> Optional[Dict]:
    """Get Server Basic Configuration"""
    return await instance._execute_async_request("POST", "/config/server-base")


@api_guard(raise_when_closed=True)
async def get_agent_models(
    instance, mac_address: str, client_id: str, selected_module: Dict
) -> Optional[Dict]:
    """Fetch proxy model configuration"""
    return await instance._execute_async_request(
        "POST",
        "/config/agent-models",
        json={
            "macAddress": mac_address,
            "clientId": client_id,
            "selectedModule": selected_module,
        },
    )


@api_guard("Failed to get replacement word")
async def get_correct_words(instance, mac_address: str) -> Optional[Dict]:
    """Get Smart Replace Words"""
    return await instance._execute_async_request(
        "POST", "/config/correct-words",
        json={"macAddress": mac_address}
    )


@api_guard("Failed to generate and save chat record summary")
async def generate_and_save_chat_summary(instance, session_id: str) -> Optional[Dict]:
    """Generates and saves the chat record summary (calls during the daemon and returns silently when service is closed None）"""
    return await instance._execute_async_request(
        "POST",
        f"/agent/chat-summary/{session_id}/save",
    )


@api_guard("Failed to generate and save chat titles")
async def generate_and_save_chat_title(instance, session_id: str) -> Optional[Dict]:
    """Generates and saves chat titles (calls during the daemon, returns silently when service is closed) None）"""
    return await instance._execute_async_request(
        "POST",
        f"/agent/chat-title/{session_id}/generate",
    )


@api_guard("TTSFailed to report")
async def report(
    instance, mac_address: str, session_id: str, chat_type: int, content: str, audio, report_time
) -> Optional[Dict]:
    """We're gonna need a walk-in."""
    if not content:
        return None
    return await instance._execute_async_request(
        "POST",
        f"/agent/chat-history/report",
        json={
            "macAddress": mac_address,
            "sessionId": session_id,
            "chatType": chat_type,
            "content": content,
            "reportTime": report_time,
            "audioBase64": (
                base64.b64encode(audio).decode("utf-8") if audio else None
            ),
        },
    )


@api_guard("Address Book Search Failed")
async def lookup_address_book(instance, caller_mac: str, nickname: str) -> Optional[Dict]:
    """Find Target Device by Nick"""
    return await instance._execute_async_request(
        "GET",
        f"/device/address-book/lookup?callerMac={caller_mac}&nickname={nickname}",
    )


def init_service(config):
    ManageApiClient(config)


def manage_api_http_safe_close():
    ManageApiClient.safe_close()
