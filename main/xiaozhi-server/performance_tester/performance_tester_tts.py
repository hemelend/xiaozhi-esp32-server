import asyncio
import logging
import os
import time
import threading
from typing import Dict
import yaml
from tabulate import tabulate

# Ensure from core.utils.tts Import create_tts_instance
from core.utils.tts import create_instance as create_tts_instance
from config.settings import load_config

# Set global log level to WARNING
logging.basicConfig(level=logging.WARNING)

description = "Non-current speech synthesis performance test"


class TTSPerformanceTester:
    def __init__(self, config):
        self.config = config
        self.test_sentences = self.config.get("module_test", {}).get(
            "test_sentences",
            [
                "Naga-san, nine years old, at the beginning of the Twilight Spring.；",
                "The likeness of your wife is that she may look down upon the world, or she may take in her arms, or she may be in her chambers, or she may be cast out of the dust by a gift. It's fun, but it's not the same.，",
                "For every reason of the past, if it were to be the same, it would not be clear to me that I have not been able to remember. Zippen made a mistake。",
            ],
        )
        self.results = {}

    async def _test_tts(self, tts_name: str, config: Dict) -> Dict:
        """Test individualTTSModule Performance"""
        try:
            token_fields = ["access_token", "api_key", "token"]
            if any(
                field in config
                and any(x in config[field] for x in ["Yours.", "placeholder"])
                for field in token_fields
            ):
                print(f"TTS {tts_name}: no access_token or api_key is configured; skipping.")
                return {"name": tts_name, "errors": 1}

            module_type = config.get("type", tts_name)
            tts = create_tts_instance(module_type, config, delete_audio_file=True)

            # Provide a mock connection for providers that access conn.sample_rate.
            class MockConn:
                sample_rate = 16000
                audio_format = "pcm"
                stop_event = threading.Event()
                client_abort = False
                headers = {}
            tts.conn = MockConn()

            # Provide a mock encoder for providers that expect opus_encoder.
            class MockOpusEncoder:
                pass
            if not hasattr(tts, 'opus_encoder') or tts.opus_encoder is None:
                tts.opus_encoder = MockOpusEncoder()

            print(f"Test TTS: {tts_name}")

            # Connection Test
            tmp_file = tts.generate_filename()
            await tts.text_to_speak("Connection Test", tmp_file)

            if not tmp_file or not os.path.exists(tmp_file):
                print(f"{tts_name} Connection failed")
                return {"name": tts_name, "errors": 1}

            total_time = 0
            test_count = len(self.test_sentences[:3])

            for i, sentence in enumerate(self.test_sentences[:2], 1):
                start = time.time()
                tmp_file = tts.generate_filename()
                await tts.text_to_speak(sentence, tmp_file)
                duration = time.time() - start
                total_time += duration

                if tmp_file and os.path.exists(tmp_file):
                    print(f"{tts_name} [{i}/{test_count}] Test successful.")
                else:
                    print(f"{tts_name} [{i}/{test_count}] Test failed")
                    return {"name": tts_name, "errors": 1}

            return {
                "name": tts_name,
                "avg_time": total_time / test_count,
                "errors": 0,
            }

        except Exception as e:
            print(f"{tts_name} Test failed: {str(e)}")
            return {"name": tts_name, "errors": 1}

    def _print_results(self):
        """Print Test Results"""
        if not self.results:
            print("It's not working.TTSTest Results")
            return

        headers = ["TTSModules", "Average time-consuming(s)", "Test sentences", "Status"]
        table_data = []

        # Collection and disaggregation of all data
        valid_results = []
        error_results = []

        for name, data in self.results.items():
            if data["errors"] == 0:
                # Normal results
                avg_time = f"{data['avg_time']:.3f}"
                test_count = len(self.test_sentences[:3])
                status = "✅ Normal"

                # Save values for sorting
                valid_results.append({
                    "name": name,
                    "avg_time": avg_time,
                    "test_count": test_count,
                    "status": status,
                    "sort_key": data['avg_time']
                })
            else:
                # Error Result
                avg_time = "-"
                test_count = "0/3"

                # Default error type is network error
                error_type = "Network error"
                status = f"❌ {error_type}"

                error_results.append([name, avg_time, test_count, status])

        # Sort in average time-consuming order
        valid_results.sort(key=lambda x: x["sort_key"])

        # Converts a valid result after sorting to table data
        for result in valid_results:
            table_data.append([
                result["name"],
                result["avg_time"],
                result["test_count"],
                result["status"]
            ])

        # Add error result to end of table data
        table_data.extend(error_results)

        print("\nTTSPerformance test results:")
        print(
            tabulate(
                table_data,
                headers=headers,
                tablefmt="grid",
                colalign=("left", "right", "right", "left"),
            )
        )
        print("\nTest Note:")
        print("- Timeout Control: Maximum waiting time for individual requests10s")
        print("- Error Handling: Cannot connect and timeout as network error")
        print("- Sort order: average latency, fastest first")

    async def run(self):
        """Perform testing"""
        print("Starting TTS performance tests...")

        if not self.config.get("TTS"):
            print("No TTS providers are configured.")
            return

        # Test each configured TTS provider.
        tasks = []
        for tts_name, config in self.config.get("TTS", {}).items():
            tasks.append(self._test_tts(tts_name, config))

        # And you're running tests.
        results = await asyncio.gather(*tasks)

        # Save all results, including errors
        for result in results:
            self.results[result["name"]] = result

        # Print Results
        self._print_results()


# For...performance_tester.pyCall Requirements
async def main():
    config = await load_config()
    tester = TTSPerformanceTester(config)
    await tester.run()


if __name__ == "__main__":
    asyncio.run(main())
