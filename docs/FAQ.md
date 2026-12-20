# Frequently asked questions ❓

### 1. Why does Xiaozhi recognize my speech as Korean, Japanese, or English? 🇰🇷

Check whether `models/SenseVoiceSmall/model.pt` exists. If it is missing, download it using the instructions in the [speech recognition model guide](Deployment.md).

### 2. Why do I get "TTS task error: file does not exist"? 📁

Check that the `libopus` and `ffmpeg` libraries are installed in your Conda environment.

If they are missing, install them:

```
conda install conda-forge::libopus
conda install conda-forge::ffmpeg
```

### 3. Why does TTS often fail or time out? ⏰

If `EdgeTTS` consistently fails, check whether you are using a network proxy or VPN. If so, try disabling it and retrying.

If you are using Doubao TTS from Volcano Engine and it often fails, consider switching to a paid plan. The test plan supports only two concurrent requests.

### 4. Wi-Fi connects to my self-hosted server, but 4G does not. 🔐

The device firmware requires a secure connection when using 4G. You can resolve this in either of the following ways:

1. Modify the code. See [this video](https://www.bilibili.com/video/BV18MfTYoE85).

2. Configure an SSL certificate with Nginx. See [this guide](https://icnt94i5ctj4.feishu.cn/docx/GnYOdMNJOoRCljx1ctecsj9cnRe).

### 5. How can I make Xiaozhi respond faster? ⚡

The default configuration is designed to keep costs low. Beginners should start with the free default models to get the system running, then optimize for speed.

To improve response time, try switching components to the streaming configuration. Streaming configuration has been supported since version `0.5.2` and improves response time by approximately `2.5 seconds` compared with earlier versions.

| Component | Free starter configuration | Streaming configuration |
|:---:|:---:|:---:|
| ASR (speech recognition) | FunASR (local) | 👍 Xunfei streaming ASR |
| LLM (large language model) | glm-4-flash (Zhipu) | 👍 qwen-flash (Alibaba Cloud Bailian) |
| VLLM (vision-language model) | glm-4v-flash (Zhipu) | 👍 qwen3.5-flash (Alibaba Cloud Bailian) |
| TTS (speech synthesis) | EdgeTTS (Microsoft) | 👍 Huoshan streaming TTS |
| Intent recognition | function_call | function_call |
| Memory | mem_local_short (local short-term memory) | mem_local_short (local short-term memory) |

For component response-time measurements, see the [Xiaozhi component performance report](https://github.com/xinnan-tech/xiaozhi-performance-research). You can use its test methods in your own environment.

### 6. Xiaozhi interrupts me when I pause while speaking. 🗣️

In the configuration file, increase the value of `min_silence_duration_ms` (for example, set it to `1000`):

```yaml
VAD:
  SileroVAD:
    threshold: 0.5
    model_dir: models/snakers4_silero-vad
    min_silence_duration_ms: 700  # Increase this value if you pause for longer while speaking.
```

### 7. Deployment guides
1. [Deploy the minimal setup](./Deployment.md)
2. [Deploy all modules](./Deployment_all.md)
3. [Deploy an MQTT gateway using MQTT and UDP](./mqtt-gateway-integration.md)
4. [Automatically update the full-module source deployment](./dev-ops-integration.md)
5. [Integrate with Nginx](https://github.com/xinnan-tech/xiaozhi-esp32-server/issues/791)
6. [Build a Docker image after modifying the source](./docker-build.md)

### 8. Firmware guides
1. [Build the ESP32 firmware](./firmware-build.md)
2. [Configure a custom OTA server in prebuilt firmware](./firmware-setting.md)
3. [Configure automatic OTA updates for a single-module deployment](./ota-upgrade-guide.md)

### 9. Integration guides
1. [Enable phone-number registration in the control panel](./ali-sms-integration.md)
2. [Integrate Home Assistant for smart-home control](./homeassistant-integration.md)
3. [Enable visual models for image recognition](./mcp-vision-integration.md)
4. [Deploy an MCP endpoint](./mcp-endpoint-enable.md)
5. [Connect to an MCP endpoint](./mcp-endpoint-integration.md)
6. [Get device information through MCP](./mcp-get-device-info.md)
7. [Enable voiceprint recognition](./voiceprint-integration.md)
8. [Configure the News plugin source](./newsnow_plugin_config.md)
9. [Integrate the RAGFlow knowledge base](./ragflow-integration.md)
10. [Deploy a context provider](./context-provider-integration.md)
11. [Integrate PowerMem memory](./powermem-integration.md)
12. [Configure the weather plugin](./weather-integration.md)
13. [Enable the device-calling plugin](./device-call-guide.md)
14. [Enable web search](./web-search-integration.md)

### 10. Digital human guides
1. [Start the digital-human module](./digital-human-wakeword.md)
2. [Deploy a digital human on an N100 mini PC](./all-in-one-digital-human-setup.md)

### 11. Voice cloning and local speech synthesis
1. [Clone a voice in the control panel](./huoshan-streamTTS-voice-cloning.md)
2. [Integrate local IndexTTS](./index-stream-integration.md)
3. [Integrate local Fish Speech](./fish-speech-integration.md)
4. [Integrate local PaddleSpeech](./paddlespeech-deploy.md)

### 12. Performance testing
1. [Test the speed of each component](./performance_tester.md)
2. [View public test results](https://github.com/xinnan-tech/xiaozhi-performance-research)

### 13. More questions?

Submit your question through [GitHub Issues](https://github.com/xinnan-tech/xiaozhi-esp32-server/issues).