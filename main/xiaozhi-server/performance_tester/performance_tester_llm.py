import asyncio
import logging
import os
import statistics
import time
import concurrent.futures
from typing import Dict, Optional
import yaml
import aiohttp
from tabulate import tabulate
from core.utils.llm import create_instance as create_llm_instance
from config.settings import load_config

# Set the global logging level to WARNING to suppress INFO-level messages.
logging.basicConfig(level=logging.WARNING)

description = "Large Language Model Performance Test"


class LLMPerformanceTester:
    def __init__(self, config):
        self.config = config
        # Use test content that better reflects agent scenarios and includes a system prompt.
        self.system_prompt = self._load_system_prompt()
        self.test_sentences = self.config.get("module_test", {}).get(
            "test_sentences",
            [
                "Hello. I'm in a bad mood today. Can you please comfort me?？",
                "Let's find out how the weather is tomorrow.？",
                "I want to hear an interesting story. Can you tell me one?？",
                "What time is it?？",
                "I want to set up a tomorrow morning.8Lighted an alarm to remind me of the meeting.",
            ],
        )
        self.results = {}

    def _load_system_prompt(self) -> str:
        """Load System Plugin"""
        try:
            prompt_file = os.path.join(
                os.path.dirname(os.path.dirname(__file__)), self.config.get("prompt_template", "agent-base-prompt.txt")
            )
            with open(prompt_file, "r", encoding="utf-8") as f:
                content = f.read()
                # Replace template variables with test values.
                content = content.replace(
                    "{{base_prompt}}", "You are a thoughtful, friendly AI assistant."
                )
                content = content.replace(
                    "{{emojiList}}", "😀,😃,😄,😁,😊,😍,🤔,😮,😱,😢,😭,😴,😵,🤗,🙄"
                )
                content = content.replace("{{current_time}}", "2024年8月17日 12:30:45")
                content = content.replace("{{today_date}}", "2024年8月17日")
                content = content.replace("{{today_weekday}}", "Saturday")
                content = content.replace("{{lunar_date}}", "July 14th.")
                content = content.replace("{{local_address}}", "Beijing")
                content = content.replace("{{weather_info}}", "Clear skies, 25–32°C.")
                return content
        except Exception as e:
            print(f"Could not load system hint file: {e}")
            return "You are a friendly AI assistant. Respond warmly and naturally."

    def _collect_response_sync(self, llm, messages, llm_name, sentence_start):
        """Auxiliary method for the simultaneous collection of response data"""
        chunks = []
        first_token_received = False
        first_token_time = None

        try:
            response_generator = llm.response("perf_test", messages)
            chunk_count = 0
            for chunk in response_generator:
                chunk_count += 1
                # Check whether to stop after processing each group of chunks.
                if chunk_count % 10 == 0:
                    # Exit early if the current thread is marked for interruption.
                    import threading

                    if (
                        threading.current_thread().ident
                        != threading.main_thread().ident
                    ):
                        # If this is not the main thread, check whether it should stop.
                        pass

                # Check whether the chunk contains an error.
                chunk_str = str(chunk)
                if (
                    "Unusual" in chunk_str
                    or "Error" in chunk_str
                    or "502" in chunk_str.lower()
                ):
                    error_msg = chunk_str.lower()
                    print(f"{llm_name}: response contains an error: {error_msg}")
                    # Raise an exception containing the error details.
                    raise Exception(chunk_str)

                if not first_token_received and chunk.strip() != "":
                    first_token_time = time.time() - sentence_start
                    first_token_received = True
                    print(f"{llm_name} First Token: {first_token_time:.3f}s")
                chunks.append(chunk)
        except Exception as e:
            # More detailed error information.
            error_msg = str(e).lower()
            print(f"{llm_name}: error while collecting the response: {error_msg}")
            # For 502 or network errors, raise the exception for the caller to handle.
            if (
                "502" in error_msg
                or "bad gateway" in error_msg
                or "error code: 502" in error_msg
                or "Unusual" in str(e)
                or "Error" in str(e)
            ):
                raise e
            # For other errors, return any partial results.
            return chunks, first_token_time

        return chunks, first_token_time

    async def _check_ollama_service(self, base_url: str, model_name: str) -> bool:
        """异步检查 Ollama 服务状态（兼容带/v1或完整端点的base_url写法）"""
        base_url = base_url.strip().rstrip("/")
        if base_url.endswith("/chat/completions"):
            base_url = base_url[: -len("/chat/completions")].rstrip("/")
        if base_url.endswith("/v1"):
            base_url = base_url[: -len("/v1")].rstrip("/")
        async with aiohttp.ClientSession() as session:
            try:
                async with session.get(f"{base_url}/api/version") as response:
                    if response.status != 200:
                        print(f"Ollama Service not started or not accessible: {base_url}")
                        return False
                async with session.get(f"{base_url}/api/tags") as response:
                    if response.status == 200:
                        data = await response.json()
                        models = data.get("models", [])
                        if not any(model["name"] == model_name for model in models):
                            print(
                                f"Ollama Model {model_name} Not found, please use first `ollama pull {model_name}` Download"
                            )
                            return False
                    else:
                        print("Unable to access Ollama Model List")
                        return False
                return True
            except Exception as e:
                print(f"Unable to connect to Ollama Services: {str(e)}")
                return False

    async def _test_single_sentence(
        self, llm_name: str, llm, sentence: str
    ) -> Optional[Dict]:
        """Test performance of individual sentences"""
        try:
            print(f"{llm_name} Start testing.: {sentence[:20]}...")
            sentence_start = time.time()
            first_token_received = False
            first_token_time = None

            # Build a message containing the system prompt.
            messages = [
                {"role": "system", "content": self.system_prompt},
                {"role": "user", "content": sentence},
            ]

            # Use asyncio.wait_for to enforce a timeout.
            try:
                loop = asyncio.get_event_loop()
                with concurrent.futures.ThreadPoolExecutor() as executor:
                    # Create the response-collection task.
                    future = executor.submit(
                        self._collect_response_sync,
                        llm,
                        messages,
                        llm_name,
                        sentence_start,
                    )

                    # Use asyncio.wait_for to enforce a timeout.
                    try:
                        response_chunks, first_token_time = await asyncio.wait_for(
                            asyncio.wrap_future(future), timeout=10.0
                        )
                    except asyncio.TimeoutError:
                        print(f"{llm_name} Test timeout（10sec) Skip")
                        # Cancel the future.
                        future.cancel()
                        # Wait briefly to let the thread-pool task respond to cancellation.
                        try:
                            await asyncio.wait_for(
                                asyncio.wrap_future(future), timeout=1.0
                            )
                        except (
                            asyncio.TimeoutError,
                            concurrent.futures.CancelledError,
                            Exception,
                        ):
                            # Ignore all exceptions so the program can continue.
                            pass
                        return None

            except Exception as timeout_error:
                print(f"{llm_name} Deal with anomalies: {timeout_error}")
                return None

            response_time = time.time() - sentence_start
            print(f"{llm_name} Complete Response: {response_time:.3f}s")

            return {
                "name": llm_name,
                "type": "llm",
                "first_token_time": first_token_time,
                "response_time": response_time,
            }
        except Exception as e:
            error_msg = str(e).lower()
            # Check whether this is a 502 or network error.
            if (
                "502" in error_msg
                or "bad gateway" in error_msg
                or "error code: 502" in error_msg
            ):
                print(f"{llm_name}: received a 502 error; skipping the test.")
                return {
                    "name": llm_name,
                    "type": "llm",
                    "errors": 1,
                    "error_type": "502Network error",
                }
            print(f"{llm_name}: sentence test failed: {e}")
            return None

    async def _test_llm(self, llm_name: str, config: Dict) -> Dict:
        """Single step test LLM Performance"""
        try:
            # 对于 Ollama，跳过 api_key 检查并进行特殊处理
            if llm_name == "OllamaLLM" or str(config.get("type", "")).lower() == "ollama":
                base_url = config.get("base_url", "http://localhost:11434")
                model_name = config.get("model_name")
                if not model_name:
                    print("Ollama: model_name is not configured.")
                    return {
                        "name": llm_name,
                        "type": "llm",
                        "errors": 1,
                        "error_type": "Network error",
                    }

                if not await self._check_ollama_service(base_url, model_name):
                    return {
                        "name": llm_name,
                        "type": "llm",
                        "errors": 1,
                        "error_type": "Network error",
                    }
            else:
                if "api_key" in config and any(
                    x in config["api_key"] for x in ["Yours.", "placeholder", "sk-xxx"]
                ):
                    print(f"Skip unconfigured LLM: {llm_name}")
                    return {
                        "name": llm_name,
                        "type": "llm",
                        "errors": 1,
                        "error_type": "Configure Error",
                    }

            # Get the actual type (for compatibility with older configurations).
            module_type = config.get("type", llm_name)
            llm = create_llm_instance(module_type, config)

            # Use UTF-8 encoding consistently.
            test_sentences = [
                s.encode("utf-8").decode("utf-8") for s in self.test_sentences
            ]

            # Create test tasks for all sentences.
            sentence_tasks = []
            for sentence in test_sentences:
                sentence_tasks.append(
                    self._test_single_sentence(llm_name, llm, sentence)
                )

            # Run all sentence tests concurrently and handle possible exceptions.
            sentence_results = await asyncio.gather(
                *sentence_tasks, return_exceptions=True
            )

            # Process results, filtering out exceptions and None values.
            valid_results = []
            for result in sentence_results:
                if isinstance(result, dict) and result is not None:
                    valid_results.append(result)
                elif isinstance(result, Exception):
                    error_msg = str(result).lower()
                    if "502" in error_msg or "bad gateway" in error_msg:
                        print(f"{llm_name}: received a 502 error; skipping the sentence test.")
                        return {
                            "name": llm_name,
                            "type": "llm",
                            "errors": 1,
                            "error_type": "502Network error",
                        }
                    else:
                        print(f"{llm_name}: sentence test failed: {result}")

            if not valid_results:
                print(
                    f"{llm_name}: no valid results; check the network and configuration."
                )
                return {
                    "name": llm_name,
                    "type": "llm",
                    "errors": 1,
                    "error_type": "Network error",
                }

            # Treat the test as failed if there are too few valid results.
            if len(valid_results) < len(test_sentences) * 0.3:  # At least.30%Success rate
                print(
                    f"{llm_name}: too few successful sentences "
                    f"({len(valid_results)}/{len(test_sentences)}); the network or service may be unstable."
                )
                return {
                    "name": llm_name,
                    "type": "llm",
                    "errors": 1,
                    "error_type": "Network error",
                }

            first_token_times = [
                r["first_token_time"]
                for r in valid_results
                if r.get("first_token_time")
            ]
            response_times = [r["response_time"] for r in valid_results]

            # Filter outliers (values more than three standard deviations away).
            if len(response_times) > 1:
                mean = statistics.mean(response_times)
                stdev = statistics.stdev(response_times)
                filtered_times = [t for t in response_times if t <= mean + 3 * stdev]
            else:
                filtered_times = response_times

            return {
                "name": llm_name,
                "type": "llm",
                "avg_response": sum(response_times) / len(response_times),
                "avg_first_token": (
                    sum(first_token_times) / len(first_token_times)
                    if first_token_times
                    else 0
                ),
                "success_rate": f"{len(valid_results)}/{len(test_sentences)}",
                "errors": 0,
            }
        except Exception as e:
            error_msg = str(e).lower()
            if "502" in error_msg or "bad gateway" in error_msg:
                print(f"LLM {llm_name}: received a 502 error; skipping the test.")
            else:
                print(f"LLM {llm_name} Test failed: {str(e)}")
            error_type = "Network error"
            if "timeout" in str(e).lower():
                error_type = "Timeout Connection"
            return {
                "name": llm_name,
                "type": "llm",
                "errors": 1,
                "error_type": error_type,
            }

    def _print_results(self):
        """Print Test Results"""
        print("\n" + "=" * 50)
        print("LLM Performance test results")
        print("=" * 50)

        if not self.results:
            print("No test results available")
            return

        headers = ["Model Name", "Average response time(s)", "FirstTokenTime(s)", "Success rate", "Status"]
        table_data = []

        # Collect and categorize all data.
        valid_results = []
        error_results = []

        for name, data in self.results.items():
            if data["errors"] == 0:
                # Successful result.
                avg_response = f"{data['avg_response']:.3f}"
                avg_first_token = (
                    f"{data['avg_first_token']:.3f}"
                    if data["avg_first_token"] > 0
                    else "-"
                )
                success_rate = data.get("success_rate", "N/A")
                status = "✅ Normal"

                # Save the value used for sorting.
                first_token_value = (
                    data["avg_first_token"]
                    if data["avg_first_token"] > 0
                    else float("inf")
                )

                valid_results.append(
                    {
                        "name": name,
                        "avg_response": avg_response,
                        "avg_first_token": avg_first_token,
                        "success_rate": success_rate,
                        "status": status,
                        "sort_key": first_token_value,
                    }
                )
            else:
                # Error result.
                avg_response = "-"
                avg_first_token = "-"
                success_rate = "0/5"

                # Get the specific error type.
                error_type = data.get("error_type", "Network error")
                status = f"❌ {error_type}"

                error_results.append(
                    [name, avg_response, avg_first_token, success_rate, status]
                )

        # Sort by time to first token in ascending order.
        valid_results.sort(key=lambda x: x["sort_key"])

        # Convert the sorted valid results to table data.
        for result in valid_results:
            table_data.append(
                [
                    result["name"],
                    result["avg_response"],
                    result["avg_first_token"],
                    result["success_rate"],
                    result["status"],
                ]
            )

        # Append error results to the table data.
        table_data.extend(error_results)

        print(tabulate(table_data, headers=headers, tablefmt="grid"))
        print("\nTest Note:")
        print("- Test content: Smart dialogue scene with complete system hints")
        print("- Timeout: up to 10 seconds per request")
        print("- Error handling: 502 responses and network errors are skipped")
        print("- Success rate: successful responses divided by total test sentences")
        print("\nTest complete.")

    async def run(self):
        """Perform a full-scale walk test"""
        print("Checking available LLM providers...")

        # Create all test tasks.
        all_tasks = []

        # LLM test tasks.
        if self.config.get("LLM") is not None:
            for llm_name, config in self.config.get("LLM", {}).items():
                # Validate the configuration.
                if llm_name == "CozeLLM":
                    if any(x in config.get("bot_id", "") for x in ["Yours."]) or any(
                        x in config.get("user_id", "") for x in ["Yours."]
                    ):
                        print(f"LLM {llm_name}: bot_id or user_id is not configured; skipping.")
                        continue
                elif "api_key" in config and any(
                    x in config["api_key"] for x in ["Yours.", "placeholder", "sk-xxx"]
                ):
                    print(f"LLM {llm_name}: api_key is not configured; skipping.")
                    continue

                # 对于 Ollama，先检查服务状态
                if llm_name == "OllamaLLM" or str(config.get("type", "")).lower() == "ollama":
                    base_url = config.get("base_url", "http://localhost:11434")
                    model_name = config.get("model_name")
                    if not model_name:
                        print("Ollama: model_name is not configured.")
                        continue

                    if not await self._check_ollama_service(base_url, model_name):
                        continue

                print(f"Add LLM Test Job: {llm_name}")
                all_tasks.append(self._test_llm(llm_name, config))

        print(f"\nFound {len(all_tasks)} available LLM providers.")
        print("\nStart simultaneous testing of all modules...\n")

        # Run all test tasks concurrently, with an independent timeout for each task.
        async def test_with_timeout(task, timeout=30):
            """Add timeout protection for each test task"""
            try:
                return await asyncio.wait_for(task, timeout=timeout)
            except asyncio.TimeoutError:
                print(f"Test Task Timeout（{timeout}sec) Skip")
                return {
                    "name": "Unknown",
                    "type": "llm",
                    "errors": 1,
                    "error_type": "Timeout Connection",
                }
            except Exception as e:
                print(f"Test Job Abnormal: {str(e)}")
                return {
                    "name": "Unknown",
                    "type": "llm",
                    "errors": 1,
                    "error_type": "Network error",
                }

        # Add timeout protection to each task.
        protected_tasks = [test_with_timeout(task) for task in all_tasks]

        # Run all test tasks concurrently.
        all_results = await asyncio.gather(*protected_tasks, return_exceptions=True)

        # Process the results.
        for result in all_results:
            if isinstance(result, dict):
                if result.get("errors") == 0:
                    self.results[result["name"]] = result
                else:
                    # Record the error so the failed status can be displayed.
                    if result.get("name") != "Unknown":
                        self.results[result["name"]] = result
            elif isinstance(result, Exception):
                print(f"The test results deal with anomalies.: {str(result)}")

        # Print the results.
        print("\nGenerate test reports...")
        self._print_results()


async def main():
    config = await load_config()
    tester = LLMPerformanceTester(config)
    await tester.run()


if __name__ == "__main__":
    asyncio.run(main())
