# Component Performance Tester

This tool tests ASR, streaming ASR, LLM, non-streaming TTS, streaming TTS, and VLLM performance.

## 1. Install dependencies

Run from the repository root:

```bash
cd main/xiaozhi-server
pip install -r requirements.txt
```

The test script imports `yaml`, `aiohttp`, and `tabulate`. Install `tabulate` if it is missing; it is not currently included in `requirements.txt`, and `edge-tts` is installed as an indirect dependency.

## 2. Create the local configuration

Create `main/xiaozhi-server/data/.config.yaml`, if it does not exist, and add the parameters for the ASR, streaming ASR, LLM, non-streaming TTS, streaming TTS, and VLLM providers you want to test.

Example:

```yaml
LLM:
  ChatGLMLLM:
    type: openai
    # glm-4-flash is free, but registration and an API key are required.
    model_name: glm-4-flash
    url: https://open.bigmodel.cn/api/paas/v4/
    api_key: <your-chatglm-api-key>

TTS:
  EdgeTTS:
    type: edge
    voice: zh-CN-XiaoxiaoNeural

VLLM:
  ChatGLMVLLM:
    type: openai
    model_name: glm-4v-flash
    url: https://open.bigmodel.cn/api/paas/v4/
    api_key: <your-api-key>

ASR:
  FunASR:
    type: fun_local
    model_dir: models/SenseVoiceSmall
    language: auto
```

## 3. Run the test

Run the script from `main/xiaozhi-server`:

```bash
python performance_tester.py
```

## Notes

- `docs/performance_tester.md` is in the repository's `docs/` directory. Run the script itself from `main/xiaozhi-server`.
- The script merges `config.yaml` and `data/.config.yaml` for LLM, VLLM, and non-streaming TTS tests. This means it tests providers with valid API keys from the merged configuration, not only values copied in `.config.yaml`. Placeholder API keys are skipped.
- Streaming and local ASR use separate configuration rules. The script checks `data/` for `*.config.yaml`; only the `ASR` section is used. It does not use the default ASR value from `config.yaml`. To test ASR, add the provider configuration to `data/.config.yaml`.
- Streaming ASR always tests `DoubaoStreamASR`, `Qwen3ASRFlash`, and `XunfeiStreamASR`. These providers contain placeholder keys in `config.yaml`; latency is measured only when a provider has a real key in `data/.config.yaml`.
- The VLLM configuration must be in `data/.config.yaml` under `VLLM:`. An empty key disables the whole provider and causes the test to skip it.
- Streaming TTS tests the configured providers.

| Provider | Behavior |
|---|---|
| `AliyunStreamTTS` | Calls are unconditional. |
| `HuoshanDoubleStreamTTS` | Calls are unconditional. |
| `PaddleSpeechTTS` | Calls are unconditional. |
| `IndexStreamTTS` | Calls are unconditional. |
| `LinkeraiTTS` | If the provider is absent from `config.yaml`, it is skipped. |
| `AliBLTTS` | Uses placeholder detection in the merged configuration. |
| `XunFeiTTS` | Uses placeholder detection in the merged configuration. |

For `AliBLTTS` and `XunFeiTTS`, replace placeholder keys in `.config.yaml` with real keys. To skip a provider, leave the key name unassigned in `.config.yaml`.

Providers marked as unconditional (`AliyunStreamTTS`, `HuoshanDoubleStreamTTS`, `PaddleSpeechTTS`, `IndexStreamTTS`) record a failure if the provider is missing or empty. The test still continues for other items. Guarded providers (`AliBLTTS`, `XunFeiTTS`, `LinkeraiTTS`) are skipped and do not add result records.
