import asyncio
from typing import List, Dict, TYPE_CHECKING

if TYPE_CHECKING:
    from core.connection import ConnectionHandler
from ..base import IntentProviderBase
from plugins_func.functions.play_music import initialize_music_handler
from plugins_func.functions.hass_init import _devices_text, _hass_plugin_config
from config.logger import setup_logging
from core.utils.util import get_system_error_response
import re
import json
import hashlib
import time



TAG = __name__
logger = setup_logging()


class IntentProvider(IntentProviderBase):
    def __init__(self, config):
        super().__init__(config)
        self.llm = None
        self.promot = ""
        # Import the global cache manager.
        from core.utils.cache.manager import cache_manager, CacheType

        self.cache_manager = cache_manager
        self.CacheType = CacheType
        self.history_count = 4  # Default Use Recent4Record of the article dialogue

    def get_intent_system_prompt(self, functions_list: str) -> str:
        """
        Generate system hints according to the configuration ' s intent options and available function dynamics
        Args:
            functions: List of available functions,JSONFormat String
        Returns:
            Formatted System Hints
        """

        # Build the function description.
        functions_desc = "List of available functions:\n"
        for func in functions_list:
            func_info = func.get("function", {})
            name = func_info.get("name", "")
            desc = func_info.get("description", "")
            params = func_info.get("parameters", {})

            functions_desc += f"\nFunction Name: {name}\n"
            functions_desc += f"Description: {desc}\n"

            if params:
                functions_desc += "Parameters:\n"
                for param_name, param_info in params.get("properties", {}).items():
                    param_desc = param_info.get("description", "")
                    param_type = param_info.get("type", "")
                    functions_desc += f"- {param_name} ({param_type}): {param_desc}\n"

            functions_desc += "---\n"

        prompt = (
            "You are an intent-classification assistant. Analyze the user's latest "
            "message and select the best matching function from the list below.\n\n"
            "Output requirements:\n"
            "1. Return only valid JSON. Do not include natural-language explanations.\n"
            "2. Return an object with a function_call field containing a name.\n"
            "3. Include arguments when the selected function requires them.\n\n"
            "Context-only queries:\n"
            "For questions about the current time, date, lunar calendar, or city, "
            "return result_for_context. The system will answer using context data; "
            "do not call another function for these questions.\n\n"
            "Exit handling:\n"
            "Call handle_exit_intent only when the user explicitly asks to end the "
            "conversation. Questions such as 'Why did you leave?' are not exit "
            "commands; use continue_chat instead.\n\n"
            f"{functions_desc}\n"
            "How to classify:\n"
            "1. Identify the user's intent.\n"
            "2. Check whether it is a context-only query described above.\n"
            "3. Select the closest matching function and provide its required arguments.\n"
            '4. If no function matches, return {"function_call": {"name": "continue_chat"}}.\n\n'
            "Examples:\n"
            'User: What time is it?\n'
            'Assistant: {"function_call": {"name": "result_for_context"}}\n'
            'User: What is the current battery level?\n'
            'Assistant: {"function_call": {"name": "get_battery_level", "arguments": {"response_success": "Current battery level is {value}%", "response_failure": "Unable to get the current battery level"}}}\n'
            'User: Set screen brightness to 50%.\n'
            'Assistant: {"function_call": {"name": "self_screen_set_brightness", "arguments": {"brightness": 50}}}\n'
            'User: I want to end this conversation.\n'
            'Assistant: {"function_call": {"name": "handle_exit_intent", "arguments": {"say_goodbye": "goodbye"}}}\n'
            'User: Hello.\n'
            'Assistant: {"function_call": {"name": "continue_chat"}}\n\n'
            "For a message containing multiple commands, return a JSON object with "
            "a function_calls array containing the corresponding calls. Never add "
            "comments, Markdown, emojis, or any other text outside the JSON."
        )
        return prompt

    async def replyResult(self, text: str, original_text: str):
        """Use asyncio.to_thread Avoid blocking event cycle"""
        try:
            user_prompt = (
                "Using the context above, reply directly and naturally to the user. "
                "The user's message is: "
                + original_text
            )
            # Run the synchronous blocking call in a thread pool with to_thread so the event loop is not blocked.
            llm_result = await asyncio.to_thread(
                self.llm.response_no_stream,
                system_prompt=text,
                user_prompt=user_prompt,
            )
            return llm_result
        except Exception as e:
            logger.bind(tag=TAG).error(f"Error in generating reply result: {e}")
            return get_system_error_response(self.config)

    async def detect_intent(
        self, conn: "ConnectionHandler", dialogue_history: List[Dict], text: str
    ) -> str:
        if not self.llm:
            raise ValueError("LLM provider not set")
        if conn.func_handler is None:
            return '{"function_call": {"name": "continue_chat"}}'

        # Record the overall start time.
        total_start_time = time.time()

        # Log the model being used.
        model_info = getattr(self.llm, "model_name", str(self.llm.__class__.__name__))
        logger.bind(tag=TAG).debug(f"Use Intentional Identification Model: {model_info}")

        # Compute the cache key.
        cache_key = hashlib.md5((conn.device_id + text).encode()).hexdigest()

        # Check the cache.
        cached_intent = self.cache_manager.get(self.CacheType.INTENT, cache_key)
        if cached_intent is not None:
            cache_time = time.time() - total_start_time
            logger.bind(tag=TAG).debug(
                f"Using cached intent: {cache_key} -> {cached_intent}; "
                f"elapsed time: {cache_time:.4f} seconds"
            )
            return cached_intent

        if self.promot == "":
            functions = conn.func_handler.get_functions()
            if hasattr(conn, "mcp_client"):
                mcp_tools = conn.mcp_client.get_available_tools()
                if mcp_tools is not None and len(mcp_tools) > 0:
                    if functions is None:
                        functions = []
                    functions.extend(mcp_tools)

            self.promot = self.get_intent_system_prompt(functions)

        music_config = initialize_music_handler(conn)
        music_file_names = music_config["music_file_names"]
        prompt_music = f"{self.promot}\n<musicNames>{music_file_names}\n</musicNames>"

        plugin_config = _hass_plugin_config(conn.config.get("plugins", {}))
        devices_text = _devices_text(plugin_config.get("devices", ""))
        if devices_text:
            hass_prompt = (
                "\nHere is the list of smart devices and their entity IDs. "
                "Use them to control Home Assistant.\n"
            )
            prompt_music += hass_prompt + devices_text + "\n"

        logger.bind(tag=TAG).debug(f"User prompt: {prompt_music}")

        # Build the prompt from the user's conversation history.
        msgStr = ""

        # Get the recent conversation history.
        start_idx = max(0, len(dialogue_history) - self.history_count)
        for i in range(start_idx, len(dialogue_history)):
            msgStr += f"{dialogue_history[i].role}: {dialogue_history[i].content}\n"

        msgStr += f"User: {text}\n"
        user_prompt = f"current dialogue:\n{msgStr}"

        # Record when preprocessing finishes.
        preprocess_time = time.time() - total_start_time
        logger.bind(tag=TAG).debug(
            f"Intent preprocessing completed in {preprocess_time:.4f} seconds"
        )

        # Use the LLM for intent recognition.
        llm_start_time = time.time()
        logger.bind(tag=TAG).debug(f"StartLLMIntentional Recognition Call, Model: {model_info}")

        try:
            # Run the synchronous blocking call in a thread pool with to_thread to avoid blocking the event loop.
            intent = await asyncio.to_thread(
                self.llm.response_no_stream,
                system_prompt=prompt_music,
                user_prompt=user_prompt,
            )
        except Exception as e:
            logger.bind(tag=TAG).error(f"Error in intent detection LLM call: {e}")
            return '{"function_call": {"name": "continue_chat"}}'

        # Record when the LLM call finishes.
        llm_time = time.time() - llm_start_time
        logger.bind(tag=TAG).debug(
            f"Intent model call completed: model={model_info}, "
            f"elapsed time={llm_time:.4f} seconds"
        )

        # Record when postprocessing starts.
        postprocess_start_time = time.time()

        # Clean and parse the response.
        intent = intent.strip()
        # Try to extract the JSON portion.
        match = re.search(r"\{.*\}", intent, re.DOTALL)
        if match:
            intent = match.group(0)

        # Record the total processing time.
        total_time = time.time() - total_start_time
        logger.bind(tag=TAG).debug(
            f"Intent recognition completed: model={model_info}, "
            f"total time={total_time:.4f} seconds, "
            f"LLM call={llm_time:.4f} seconds, input='{text[:20]}...'"
        )

        # Try to parse the result as JSON.
        try:
            intent_data = json.loads(intent)
            # If function_call is present, format it for processing.
            if "function_call" in intent_data:
                function_data = intent_data["function_call"]
                function_name = function_data.get("name")
                function_args = function_data.get("arguments", {})

                # Log the recognized function call.
                logger.bind(tag=TAG).info(
                    f"llm Recognized intent.: {function_name}, Parameters: {function_args}"
                )

                # Handle the different intent types.
                if function_name == "result_for_context":
                    # Handle a basic information query by building the result directly from context.
                    logger.bind(tag=TAG).info(
                        "Detectedresult_for_contextIntent, answer directly using context information"
                    )

                elif function_name == "continue_chat":
                    # Handle ordinary conversation.
                    # Keep messages that are not related to tools.
                    clean_history = [
                        msg
                        for msg in conn.dialogue.dialogue
                        if msg.role not in ["tool", "function"]
                    ]
                    conn.dialogue.dialogue = clean_history

                else:
                    # Handle the function call.
                    logger.bind(tag=TAG).info(f"Function call intention detected: {function_name}")

            # Handle caching and return consistently.
            self.cache_manager.set(self.CacheType.INTENT, cache_key, intent)
            postprocess_time = time.time() - postprocess_start_time
            logger.bind(tag=TAG).debug(
                f"Intent postprocessing completed in {postprocess_time:.4f} seconds"
            )
            return intent
        except json.JSONDecodeError:
            # Postprocessing time.
            postprocess_time = time.time() - postprocess_start_time
            logger.bind(tag=TAG).error(
                f"Could not parse intent JSON: {intent}; "
                f"postprocessing time: {postprocess_time:.4f} seconds"
            )
            # If parsing fails, default to the continue-chat intent.
            return '{"function_call": {"name": "continue_chat"}}'
