from config.logger import setup_logging
from openai import OpenAI
from urllib.parse import urlsplit
import json
from core.providers.llm.base import LLMProviderBase

TAG = __name__
logger = setup_logging()


class LLMProvider(LLMProviderBase):
    def __init__(self, config):
        self.model_name = config.get("model_name")
        self.base_url = (
            str(config.get("base_url") or "").strip() or "http://localhost:11434"
        ).rstrip("/")
        # 兼容处理用户输入完整端点的情况
        if self.base_url.endswith("/chat/completions"):
            self.base_url = self.base_url[:-len("/chat/completions")].rstrip("/")
        # Initialize OpenAI client with Ollama base URL
        # 纯主机地址补/v1（Ollama默认约定）；带路径的地址尊重用户输入，不再改写
        if not urlsplit(self.base_url).path.strip("/"):
            self.base_url = f"{self.base_url}/v1"

        self.client = OpenAI(
            base_url=self.base_url,
            api_key=config.get("api_key") or "ollama",
        )

        # Check whether this is a qwen3 model.
        self.is_qwen3 = self.model_name and self.model_name.lower().startswith("qwen3")

    def response(self, session_id, dialogue, **kwargs):
        # For qwen3 models, add the /no_think directive to the user's last message.
        if self.is_qwen3:
            # Copy the conversation list to avoid modifying the original.
            dialogue_copy = dialogue.copy()

            # Find the last user message.
            for i in range(len(dialogue_copy) - 1, -1, -1):
                if dialogue_copy[i]["role"] == "user":
                    # Add the /no_think directive before the user message.
                    dialogue_copy[i]["content"] = (
                        "/no_think " + dialogue_copy[i]["content"]
                    )
                    logger.bind(tag=TAG).debug(f"Yesqwen3Model Add/no_thinkCommand")
                    break

            # Use the modified conversation.
            dialogue = dialogue_copy

        responses = self.client.chat.completions.create(
            model=self.model_name, messages=dialogue, stream=True
        )
        is_active = True
        # Handle tags that span multiple chunks.
        buffer = ""

        try:
            for chunk in responses:
                try:
                    delta = (
                        chunk.choices[0].delta
                        if getattr(chunk, "choices", None)
                        else None
                    )
                    content = delta.content if hasattr(delta, "content") else ""

                    if content:
                        # Add the content to the buffer.
                        buffer += content

                        # Process tags in the buffer.
                        while "<think>" in buffer and "</think>" in buffer:
                            # Find and remove complete <think></think> tags.
                            pre = buffer.split("<think>", 1)[0]
                            post = buffer.split("</think>", 1)[1]
                            buffer = pre + post

                        # Handle an opening tag without a closing tag.
                        if "<think>" in buffer:
                            is_active = False
                            buffer = buffer.split("<think>", 1)[0]

                        # Handle a closing tag without an opening tag.
                        if "</think>" in buffer:
                            is_active = True
                            buffer = buffer.split("</think>", 1)[1]

                        # If processing is active and the buffer has content, yield it.
                        if is_active and buffer:
                            yield buffer
                            buffer = ""  # Empty the buffer zone

                except Exception as e:
                    logger.bind(tag=TAG).error(f"Error processing chunk: {e}")
        finally:
            responses.close()

    def response_with_functions(self, session_id, dialogue, functions=None):
        # For qwen3 models, add the /no_think directive to the user's last message.
        if self.is_qwen3:
            # Copy the conversation list to avoid modifying the original.
            dialogue_copy = dialogue.copy()

            # Find the last user message.
            for i in range(len(dialogue_copy) - 1, -1, -1):
                if dialogue_copy[i]["role"] == "user":
                    # Add the /no_think directive before the user message.
                    dialogue_copy[i]["content"] = (
                        "/no_think " + dialogue_copy[i]["content"]
                    )
                    logger.bind(tag=TAG).debug(f"Yesqwen3Model Add/no_thinkCommand")
                    break

            # Use the modified conversation.
            dialogue = dialogue_copy

        stream = self.client.chat.completions.create(
            model=self.model_name,
            messages=dialogue,
            stream=True,
            tools=functions,
        )

        is_active = True
        buffer = ""

        try:
            for chunk in stream:
                try:
                    delta = (
                        chunk.choices[0].delta
                        if getattr(chunk, "choices", None)
                        else None
                    )
                    content = delta.content if hasattr(delta, "content") else None
                    tool_calls = (
                        delta.tool_calls if hasattr(delta, "tool_calls") else None
                    )

                    # Pass tool calls through directly.
                    if tool_calls:
                        yield None, tool_calls
                        continue

                    # Process the text content.
                    if content:
                        # Add the content to the buffer.
                        buffer += content

                        # Process tags in the buffer.
                        while "<think>" in buffer and "</think>" in buffer:
                            # Find and remove complete <think></think> tags.
                            pre = buffer.split("<think>", 1)[0]
                            post = buffer.split("</think>", 1)[1]
                            buffer = pre + post

                        # Handle an opening tag without a closing tag.
                        if "<think>" in buffer:
                            is_active = False
                            buffer = buffer.split("<think>", 1)[0]

                        # Handle a closing tag without an opening tag.
                        if "</think>" in buffer:
                            is_active = True
                            buffer = buffer.split("</think>", 1)[1]

                        # If processing is active and the buffer has content, yield it.
                        if is_active and buffer:
                            yield buffer, None
                            buffer = ""  # Empty the buffer zone
                except Exception as e:
                    logger.bind(tag=TAG).error(f"Error processing function chunk: {e}")
                    continue
        finally:
            stream.close()
