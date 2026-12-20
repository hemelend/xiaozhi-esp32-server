import time
import asyncio
import logging
import statistics
import base64
from typing import Dict
from tabulate import tabulate
from core.utils.vllm import create_instance
from config.settings import load_config

# Set global log level toWARNING，DepressionINFOLevel Log
logging.basicConfig(level=logging.WARNING)

description = "Visual recognition model performance test"


class AsyncVisionPerformanceTester:
    def __init__(self, config):
        self.config = config

        self.test_images = [
            "../../docs/images/demo1.png",
            "../../docs/images/demo2.png",
        ]
        self.test_questions = [
            "What's in this picture?",
            "Please describe the contents of this picture.",
        ]

        # Load test pictures
        self.results = {"vllm": {}}

    async def _test_vllm(self, vllm_name: str, config: Dict) -> Dict:
        """Step-by-step test for single visual large model performance"""
        try:
            # InspectionAPIKey Configuration
            if "api_key" in config and any(
                x in config["api_key"] for x in ["Yours.", "placeholder", "sk-xxx"]
            ):
                print(f"⏭️  VLLM {vllm_name}: API key is not configured; skipping.")
                return {"name": vllm_name, "type": "vllm", "errors": 1}

            # Get the actual type (compatible with the old configuration)）
            module_type = config.get("type", vllm_name)
            vllm = create_instance(module_type, config)

            print(f"🖼️ Test VLLM: {vllm_name}")

            # Create all test jobs
            test_tasks = []
            for question in self.test_questions:
                for image in self.test_images:
                    test_tasks.append(
                        self._test_single_vision(vllm_name, vllm, question, image)
                    )

            # And execute all tests.
            test_results = await asyncio.gather(*test_tasks)

            # Process Results
            valid_results = [r for r in test_results if r is not None]
            if not valid_results:
                print(f"⚠️  {vllm_name} No valid data, possible configuration error")
                return {"name": vllm_name, "type": "vllm", "errors": 1}

            response_times = [r["response_time"] for r in valid_results]

            # Filter Abnormal Data
            mean = statistics.mean(response_times)
            stdev = statistics.stdev(response_times) if len(response_times) > 1 else 0
            filtered_times = [t for t in response_times if t <= mean + 3 * stdev]

            if len(filtered_times) < len(test_tasks) * 0.5:
                print(f"⚠️  {vllm_name} Inadequate data and possible network instability")
                return {"name": vllm_name, "type": "vllm", "errors": 1}

            return {
                "name": vllm_name,
                "type": "vllm",
                "avg_response": sum(response_times) / len(response_times),
                "std_response": (
                    statistics.stdev(response_times) if len(response_times) > 1 else 0
                ),
                "errors": 0,
            }

        except Exception as e:
            print(f"⚠️ VLLM {vllm_name} Test failed: {str(e)}")
            return {"name": vllm_name, "type": "vllm", "errors": 1}

    async def _test_single_vision(
        self, vllm_name: str, vllm, question: str, image: str
    ) -> Dict:
        """Test performance for individual visual problems"""
        try:
            print(f"📝 {vllm_name} Start testing.: {question[:20]}...")
            start_time = time.time()

            # Read pictures and convert them tobase64
            with open(image, "rb") as image_file:
                image_data = image_file.read()
                image_base64 = base64.b64encode(image_data).decode("utf-8")

            # Direct Access Response
            response = vllm.response(question, image_base64)
            response_time = time.time() - start_time
            print(f"✓ {vllm_name} completed in {response_time:.3f}s")

            return {
                "name": vllm_name,
                "type": "vllm",
                "response_time": response_time,
            }
        except Exception as e:
            print(f"⚠️ {vllm_name} Test failed: {str(e)}")
            return None

    def _print_results(self):
        """Print Test Results"""
        vllm_table = []
        for name, data in self.results["vllm"].items():
            if data["errors"] == 0:
                stability = data["std_response"] / data["avg_response"]
                vllm_table.append(
                    [
                        name,
                        f"{data['avg_response']:.3f}s",
                        f"{stability:.3f}",
                    ]
                )

        if vllm_table:
            print("\nLarge visual model performance line:\n")
            print(
                tabulate(
                    vllm_table,
                    headers=["Model Name", "Response time-consuming", "Stability"],
                    tablefmt="github",
                    colalign=("left", "right", "right"),
                    disable_numparse=True,
                )
            )
        else:
            print("\n⚠️ No big visual model available for testing。")

    async def run(self):
        """Perform a full-scale walk test"""
        print("🔍 Start sifting available visual large models...")

        if not self.test_images:
            print(f"\n⚠️  {self.image_root} No picture file under path to test")
            return

        # Create all test jobs
        all_tasks = []

        # VLLMTest Job
        if self.config.get("VLLM") is not None:
            for vllm_name, config in self.config.get("VLLM", {}).items():
                if "api_key" in config and any(
                    x in config["api_key"] for x in ["Yours.", "placeholder", "sk-xxx"]
                ):
                    print(f"⏭️  VLLM {vllm_name}: API key is not configured; skipping.")
                    continue
                print(f"🖼️ AddVLLMTest Job: {vllm_name}")
                all_tasks.append(self._test_vllm(vllm_name, config))

        print(f"\n✅ Found it. {len(all_tasks)} A large visual model available")
        print(f"✅ Use {len(self.test_images)} A test picture")
        print(f"✅ Use {len(self.test_questions)} A test question.")
        print("\n⏳ Start simultaneous testing of all models...\n")

        # And all the tests were sent.
        all_results = await asyncio.gather(*all_tasks, return_exceptions=True)

        # Process Results
        for result in all_results:
            if isinstance(result, dict) and result["errors"] == 0:
                self.results["vllm"][result["name"]] = result

        # Print Results
        print("\n📊 Generate test reports...")
        self._print_results()


async def main():
    config = await load_config()
    tester = AsyncVisionPerformanceTester(config)
    await tester.run()


if __name__ == "__main__":
    asyncio.run(main())
