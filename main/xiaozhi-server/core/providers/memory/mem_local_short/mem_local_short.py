from ..base import MemoryProviderBase, logger
import time
import json
import os
import yaml
from config.config_loader import get_project_dir
from config.manage_api_client import generate_and_save_chat_summary
import asyncio
from core.utils.util import check_model_key


short_term_memory_prompt = """
# A Time Memory Weaver

## Core mission
Build a growthable dynamic memory network to maintain the information evolution trajectory while retaining key information in limited space
Summary based on the proceedings of the dialogueuserto provide a more personalized service in future dialogues

## Memories.
### 1. 3D memory assessment (per update required)）
| Dimensions       | Assessment criteria                  | Weights |
|------------|---------------------------|--------|
| Time limits     | Freshness of information (by dialogue cycle)） | 40%    |
| Emotional strength   | Ham💖Tags/Number of references repeated     | 35%    |
| Association density   | Number of connections to other information      | 25%    |

### 2. Dynamic updating mechanism
**Example of name change processing：**
Original memory："Previous Name": ["张三"], "Current Name": "Zhang Sanfeng"
Trigger condition: When detected「I'm...X」「Call me.Y」When you name the signal
Operating Process：
1. Move old name into"Previous Name"List
2. Record Name Timeaxies："2024-02-15 14:32:Enable Zhang Sanfeng"
3. Add to Memory Cube：「From Zhang San to Zhang Sanfeng's identity changed.」

### 3. Space optimization strategy
- **Information Compression**：Increase density with a symbol system
  - ✅"Zhang Sanfeng[North/Soft workers/🐱]"
  - ❌"Beijing software engineer, cat."
- **Early warning of phase-out**：When total word count≥900Time Trigger
  1. Remove weights<60and3Can not open message
  2. Merge similar entries (retain the nearest time stamp)）

## Memory Structure
The output format must be parsablejsonString, without explanation, comment and description, save memory only to extract information from the dialogue and do not mix examples
```json
{
  "Time and Space Files": {
    "Identity profile": {
      "Current Name": "",
      "Feature Tags": []
    },
    "Memory Cube": [
      {
        "Events": "New companies on board",
        "Timetamp": "2024-03-20",
        "Emotional values": 0.9,
        "Link": ["Afternoon tea"],
        "Preserve period": 30
      }
    ]
  },
  "Network": {
    "HF topics": {"Career": 12},
    "Dark Line Contact": [""]
  },
  "Pending response": {
    "Urgent matters": ["Tasks to be addressed immediately"],
    "Potential care": ["Voluntary assistance"]
  },
  "Highlight": [
    "The most moving moment, a strong emotional expression.，userThe original."
  ]
}
```
"""


def extract_json_data(json_code):
    start = json_code.find("```json")
    # FromstartStart finding the next one.```End
    end = json_code.find("```", start + 1)
    # print("start:", start, "end:", end)
    if start == -1 or end == -1:
        try:
            jsonData = json.loads(json_code)
            return json_code
        except Exception as e:
            print("Error:", e)
        return ""
    jsonData = json_code[start + 7 : end]
    return jsonData


TAG = __name__


class MemoryProvider(MemoryProviderBase):
    def __init__(self, config, summary_memory):
        super().__init__(config)
        self.short_memory = ""
        self.save_to_file = True
        self.memory_path = get_project_dir() + "data/.memory.yaml"
        self.load_memory(summary_memory)

    def init_memory(
        self, role_id, llm, summary_memory=None, save_to_file=True, **kwargs
    ):
        super().init_memory(role_id, llm, **kwargs)
        self.save_to_file = save_to_file
        self.load_memory(summary_memory)

    def load_memory(self, summary_memory):
        # apiReturn directly after extracting summary memory
        if summary_memory or not self.save_to_file:
            self.short_memory = summary_memory
            return

        all_memory = {}
        if os.path.exists(self.memory_path):
            with open(self.memory_path, "r", encoding="utf-8") as f:
                all_memory = yaml.safe_load(f) or {}
        if self.role_id in all_memory:
            self.short_memory = all_memory[self.role_id]

    def save_memory_to_file(self):
        all_memory = {}
        if os.path.exists(self.memory_path):
            with open(self.memory_path, "r", encoding="utf-8") as f:
                all_memory = yaml.safe_load(f) or {}
        all_memory[self.role_id] = self.short_memory
        with open(self.memory_path, "w", encoding="utf-8") as f:
            yaml.dump(all_memory, f, allow_unicode=True)

    async def save_memory(self, msgs, session_id=None):
        # Model information for printing
        model_info = getattr(self.llm, "model_name", str(self.llm.__class__.__name__))
        logger.bind(tag=TAG).debug(f"Use memory preservation model: {model_info}")
        api_key = getattr(self.llm, "api_key", None)
        memory_key_msg = check_model_key("Memories summary.LLM", api_key)
        if memory_key_msg:
            logger.bind(tag=TAG).error(memory_key_msg)
        if self.llm is None:
            logger.bind(tag=TAG).error("LLM is not set for memory provider")
            return None

        if len(msgs) < 2:
            return None

        msgStr = ""
        for msg in msgs:
            content = msg.content

            # Extract content from JSON format if present (for ASR with emotion/language tags)
            try:
                if content and content.strip().startswith("{") and content.strip().endswith("}"):
                    data = json.loads(content)
                    if "content" in data:
                        content = data["content"]
            except (json.JSONDecodeError, KeyError, TypeError):
                # If parsing fails, use original content
                pass

            if msg.role == "user":
                msgStr += f"User: {content}\n"
            elif msg.role == "assistant":
                msgStr += f"Assistant: {content}\n"
        if self.short_memory and len(self.short_memory) > 0:
            msgStr += "History：\n"
            msgStr += self.short_memory

        # Current Time
        time_str = time.strftime("%Y-%m-%d %H:%M:%S", time.localtime())
        msgStr += f"Current Time：{time_str}"

        if self.save_to_file:
            try:
                result = self.llm.response_no_stream(
                    short_term_memory_prompt,
                    msgStr,
                    max_tokens=2000,
                    temperature=0.2,
                )
                json_str = extract_json_data(result)
                json.loads(json_str)  # InspectionjsonCorrect format
                self.short_memory = json_str
                self.save_memory_to_file()
            except Exception as e:
                logger.bind(tag=TAG).error(f"Error in saving memory: {e}")
        else:
            # When?save_to_fileYesFalsetime, callJavaPeer chat record summary interface
            summary_id = session_id if session_id else self.role_id
            await generate_and_save_chat_summary(summary_id)
        logger.bind(tag=TAG).info(
            f"Save memory successful - Role: {self.role_id}, Session: {session_id}"
        )

        return self.short_memory

    async def query_memory(self, query: str) -> str:
        return self.short_memory
