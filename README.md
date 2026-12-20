[![Banners](docs/images/banner1.png)](https://github.com/xinnan-tech/xiaozhi-esp32-server)

<h1 align="center">Xiaozhi ESP32 Server</h1>

<p align="center">
An open-source backend for the Xiaozhi smart hardware project, built with modern voice interaction technologies.<br/>
Provides backend services for <a href="https://github.com/78/xiaozhi-esp32">xiaozhi-esp32</a>.<br/>
Implemented in Python, Java, and Vue, based on the <a href="https://ccnphfhqs21z.feishu.cn/wiki/M0XiwldO9iJwHikpXD5cEx71nKh">Xiaozhi Communication Protocol</a>.<br/>
Supports MQTT over UDP, WebSocket, MCP endpoints, voiceprint recognition, and knowledge bases.
</p>

<p align="center">
<a href="./docs/FAQ.md">FAQ</a>
· <a href="https://github.com/xinnan-tech/xiaozhi-esp32-server/issues">Feedback issues</a>
· <a href="./README.md#deployment">Deployment guide</a>
· <a href="https://github.com/xinnan-tech/xiaozhi-esp32-server/releases">Release notes</a>
</p>

<p align="center">
  <a href="./README.md"><img alt="Simplified Chinese" src="https://img.shields.io/badge/简体中文-DBEDFA"></a>
  <a href="./docs/readme/README_en.md"><img alt="README in English" src="https://img.shields.io/badge/English-DFE0E5"></a>
  <a href="./docs/readme/README_vi.md"><img alt="Tiếng Việt" src="https://img.shields.io/badge/Tiếng Việt-DFE0E5"></a>
  <a href="./docs/readme/README_de.md"><img alt="Deutsch" src="https://img.shields.io/badge/Deutsch-DFE0E5"></a>
  <a href="./docs/readme/README_pt_BR.md"><img alt="Português (Brasil)" src="https://img.shields.io/badge/Português (Brasil)-DFE0E5"></a>
  <a href="./docs/readme/README_es.md"><img alt="Español" src="https://img.shields.io/badge/Español-DFE0E5"></a>
  <a href="https://github.com/xinnan-tech/xiaozhi-esp32-server/releases">
    <img alt="GitHub Contributors" src="https://img.shields.io/github/v/release/xinnan-tech/xiaozhi-esp32-server?logo=docker" />
  </a>
  <a href="https://github.com/xinnan-tech/xiaozhi-esp32-server/blob/main/LICENSE">
    <img alt="GitHub pull requests" src="https://img.shields.io/badge/license-MIT-white?labelColor=black" />
  </a>
  <a href="https://github.com/xinnan-tech/xiaozhi-esp32-server">
    <img alt="stars" src="https://img.shields.io/github/stars/xinnan-tech/xiaozhi-esp32-server?color=ffcb47&labelColor=black" />
  </a>
</p>

<p align="center">
Developed with the team of Professor Siyuan Liu (South China University of Technology)
</br>
Research and development led by Professor Liu Shigen's team (South China University of Technology)
</br>
<img src="./docs/images/hnlg.jpg" alt="South China University of Technology" width="50%">
</p>

---

## Who is this for? 👥

This project works with ESP32 hardware. If you already have a compatible device and want to run your own backend for
`xiaozhi-esp32`, this project is for you.

Want to see it in action? Watch the videos below. 🎥

<table>
  <tr>
    <td>
      <a href="https://www.bilibili.com/video/BV1FMFyejExX" target="_blank">
        <picture>
          <img alt="Voice response speed" src="docs/images/demo9.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1vchQzaEse" target="_blank">
        <picture>
          <img alt="Response speed optimization" src="docs/images/demo6.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1WEcxzFEAT" target="_blank">
        <picture>
          <img alt="Xiaozhi digital human with voice wake-up" src="docs/images/demo8.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1CKVz6UEuB" target="_blank">
        <picture>
          <img alt="Device-to-device calling" src="docs/images/demo0.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1C1tCzUEZh" target="_blank">
        <picture>
          <img alt="Complex healthcare scenario" src="docs/images/demo1.png" /></picture>
      </a>
    </td>
  </tr>
  <tr>
    <td>
      <a href="https://www.bilibili.com/video/BV1VC96Y5EMH" target="_blank">
        <picture>
          <img alt="Play music, check the weather, and hear the news" src="docs/images/demo7.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV12J7WzBEaH" target="_blank">
        <picture>
          <img alt="Real-time interruption" src="docs/images/demo10.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1Co76z7EvK" target="_blank">
        <picture>
          <img alt="Identify objects from a photo" src="docs/images/demo12.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1pNXWYGEx1" target="_blank">
        <picture>
          <img alt="Control home appliances" src="docs/images/demo5.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1TJ7WzzEo6" target="_blank">
        <picture>
          <img alt="Multi-step tasks" src="docs/images/demo11.png" /></picture>
      </a>
    </td>
  </tr>
  <tr>
    <td>
      <a href="https://www.bilibili.com/video/BV1ZQKUzYExM" target="_blank">
        <picture>
          <img alt="MCP endpoint" src="docs/images/demo13.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1zUW5zJEkq" target="_blank">
        <picture>
          <img alt="Send commands over MQTT" src="docs/images/demo4.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1Exu3zqEDe" target="_blank">
        <picture>
          <img alt="Voiceprint recognition" src="docs/images/demo14.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV1CDKWemEU6" target="_blank">
        <picture>
          <img alt="Custom voice" src="docs/images/demo2.png" /></picture>
      </a>
    </td>
    <td>
      <a href="https://www.bilibili.com/video/BV12yA2egEaC" target="_blank">
        <picture>
          <img alt="Conversation in Cantonese" src="docs/images/demo3.png" /></picture>
      </a>
    </td>
  </tr>
</table>

---

## Warning ⚠️

1. This is open-source software and has no commercial relationship with any third-party API provider it connects to, including speech recognition, large language model, and speech synthesis services. We make no guarantees about the quality of these services or the security of funds held by their providers.

   We recommend choosing providers that hold the appropriate business licenses and carefully reviewing their service agreements and privacy policies. This software does not store account credentials, process payments, or assume responsibility for loss of prepaid funds.

2. This project is not feature-complete and has not undergone a cybersecurity assessment. Do not use it in production. If you deploy it on a public network for learning or evaluation, take appropriate security precautions.

---

## Deployment

![Banners](docs/images/banner2.png)

The project offers two deployment options. Choose the one that best fits your needs:

#### 🚀 Choose a deployment option
| Deployment option | Features | Best for | Guide | Resource requirements | Video tutorial |
|---------|------|---------|---------|---------|---------|
| **Minimal installation** | Voice conversations and single-agent management | Low-resource systems; configuration is stored in a file, so no database is required | [① Docker](./docs/Deployment.md) / [② Source](./docs/Deployment.md) | Running `FunASR` locally uses more memory; using API services for all components requires fewer resources | — |
| **Full installation** | Voice conversations, multi-user and multi-agent management, and the control panel | Full feature set with data stored in a database | [① Docker](./docs/Deployment_all.md) / [② Source](./docs/Deployment_all.md) / [③ Automatic source-update guide](./docs/dev-ops-integration.md) | Running `FunASR` locally uses more memory and requires a database; using API services for all components requires fewer resources | [Source deployment video](https://www.bilibili.com/video/BV1wBJhz4Ewe) |

For common questions and related tutorials, see the [FAQ](./docs/FAQ.md).

> 💡 **Note:** The following test instance runs the latest code. You can flash a device and try it out. It supports up to 6 concurrent connections, and its data is cleared daily.

```
Control panel: https://2662r3426b.vicp.fun
Control panel (mobile web): https://2662r3426b.vicp.fun/h5/index.html

Service test tool: https://2662r3426b.vicp.fun/test/
OTA endpoint: https://2662r3426b.vicp.fun/xiaozhi/ota/
WebSocket endpoint: wss://2662r3426b.vicp.fun/xiaozhi/v1/
```

#### 🚩 Configuration recommendations
> [!Note]
> This project provides two configuration options:
> 
> 1. **Free starter configuration:** Suitable for personal and home use. All components use free services, with no additional charges.
> 
> 2. **Streaming configuration:** Suitable for demonstrations, training, and scenarios with more than two concurrent connections. Streaming processing provides faster responses and a better experience.
> 
> Streaming configuration has been supported since version `0.5.2`. Compared with earlier versions, response times are approximately `2.5 seconds` faster, significantly improving the user experience.

| Component | Free starter configuration | Streaming configuration |
|:---:|:---:|:---:|
| ASR (speech recognition) | FunASR (local) | 👍 Xunfei streaming ASR |
| LLM (large language model) | glm-4-flash (Zhipu) | 👍 qwen-flash (Alibaba Cloud Bailian) |
| VLLM (vision-language model) | glm-4v-flash (Zhipu) | 👍 qwen3.5-flash (Alibaba Cloud Bailian) |
| TTS (speech synthesis) | EdgeTTS (Microsoft) | 👍 Huoshan streaming TTS |
| Intent recognition | function_call | function_call |
| Memory(Memory function) | mem_local_short(Local short-term memory) | mem_local_short(Local short-term memory) |

If you are interested in the response time of each component, see the [performance report for the Xiaozhi components](https://github.com/xinnan-tech/xiaozhi-performance-research). You can test them in your environment using the methods described in the report.

#### 🔧 Testing tools
These tools help you validate the system and choose suitable models:

| Tool | Location | How to use | Description |
|:---:|:---|:---:|:---:|
| Audio interaction test tool | `main/digital-human/index.html` | Follow the README in `main/digital-human`, run `python start.py`, then open `http://127.0.0.1:8006/index.html` | Tests audio playback and capture, and verifies Python audio processing |
| Model response test tool | `main/xiaozhi-server/performance_tester.py` | Run `python performance_tester.py` | Tests response times for ASR, LLM, VLLM, and TTS |

> 💡 Note: Only models with configured API keys are tested.

---
## Features ✨
### Implemented ✅
![Full-module installation architecture](docs/images/deploy2.png)
| Feature | Description |
|:---:|:---|
| Core architecture | MQTT+UDP gateway, WebSocket, and HTTP servers, with console management and authentication |
| Voice interaction | Streaming ASR and TTS, voice activity detection (VAD), multilingual recognition, and audio processing |
| Voiceprint recognition | Multi-user enrollment, management, and recognition; speaker identity can be passed to the LLM for personalized responses |
| Intelligent dialogue | Supports multiple large language models (LLMs) |
| Visual perception | Supports multiple vision-language models (VLLMs) for multimodal interaction |
| Intent recognition | Supports LLM-based intent recognition and function calling, with an extensible plugin mechanism |
| Memory | Supports local short-term memory, mem0ai, and PowerMem |
| Knowledge base | Supports RAGFlow and retrieval-augmented responses |
| Tool calling | Supports client and server IoT/MCP protocols, MCP endpoints, and custom tools |
| Command delivery | Sends MQTT commands from the Smart Console to ESP32 devices |
| Management backend | Web interface for user, system, and device management; supports Chinese, English, German, Vietnamese, and Brazilian Portuguese |
| Testing tools | Includes model performance and audio interaction tests |
| Deployment | Supports Docker and local deployment, with configuration-file management |
| Plugin system | Supports built-in and custom plugins; new plugins load on the next device connection, while changes to loaded plugins require a service restart |

### Under development 🚧

For the development roadmap, see [the project board](https://github.com/users/xinnan-tech/projects/3). For FAQs and tutorials, see the [FAQ](./docs/FAQ.md).

If you are a software developer, read the [open letter to developers](docs/contributor_open_letter.md). Contributions are welcome!

---

## Product ecosystem 👬
Xiaozhi is an ecosystem. Explore other [projects in the ecosystem](https://github.com/78/xiaozhi-esp32/blob/main/README_zh.md#%E7%9B%B8%E5%85%B3%E5%BC%80%E6%BA%90%E9%A1%B9%E7%9B%AE).

---

## Supported platforms and components 📋
### LLM language models

| Integration method | Supported platforms | Free platforms |
|:---:|:---:|:---:|
| OpenAI-compatible API | Alibaba Cloud Bailian, Volcano Engine, DeepSeek, Zhipu, Gemini, iFLYTEK, LM Studio | Zhipu, Gemini |
| Ollama API | Ollama | — |
| Dify API | Dify | — |
| FastGPT API | FastGPT | — |
| Coze API | Coze | — |
| Xinference API | Xinference | — |
| Home Assistant API | Home Assistant | — |

Any LLM that supports the OpenAI API can be integrated.

---

### VLLM vision models

| Integration method | Supported platforms | Free platforms |
|:---:|:---:|:---:|
| OpenAI-compatible API | Alibaba Cloud Bailian, Zhipu ChatGLM VLLM, iFLYTEK | Zhipu ChatGLM VLLM |

Any VLLM that supports the OpenAI API can be integrated.

---

### TTS speech synthesis

| Integration method | Supported platforms | Free platforms |
|:---:|:---:|:---:|
| API | EdgeTTS, iFLYTEK, Volcano Engine, Tencent Cloud, Alibaba Cloud Bailian, CosyVoice SiliconFlow, TTS302AI, CozeCnTTS, CustomTTS, OpenAI TTS, MiniMax TTS | EdgeTTS, CosyVoice SiliconFlow (partial) |
| Local service | Fish Speech, GPT-SoVITS v2/v3, IndexTTS, PaddleSpeech | IndexTTS, PaddleSpeech, Fish Speech, GPT-SoVITS v2/v3 |

---

### VAD voice activity detection

| Type | Platform | Usage | Pricing | Notes |
|:---:|:---------:|:----:|:----:|:--:|
| VAD | SileroVAD | Local | Free | |

---

### ASR speech recognition

| Integration method | Supported platforms | Free platforms |
|:---:|:---:|:---:|
| Local | FunASR, SherpaASR, SherpaParaformerASR, VoskASR | FunASR, SherpaASR, SherpaParaformerASR, VoskASR |
| API | FunASR Server, Volcano Engine, iFLYTEK, Tencent Cloud, Alibaba Cloud Bailian, Baidu Cloud, OpenAI ASR, Groq ASR, Qwen3 ASR Flash | FunASR Server |

---

### Voiceprint recognition

| Integration method | Supported platforms | Free platforms |
|:---:|:---:|:---:|
| API | Voiceprint service (`voiceprint-api`) | — |

Voiceprint recognition requires a separately deployed [voiceprint-api](https://github.com/xinnan-tech/voiceprint-api) service (based on 3D-Speaker) and MySQL. See the [voiceprint integration guide](./docs/voiceprint-integration.md).

---

### Memory storage

| Type | Platform | Usage | Pricing | Notes |
|:------:|:---------------:|:----:|:---------:|:--:|
| Memory | mem0ai | API | 1,000 requests/month | |
| Memory | [PowerMem](./docs/powermem-integration.md) | Local summarization | Depends on LLM and database | Open source from OceanBase; supports intelligent retrieval |
| Memory | mem_local_short | Local summarization | Free | |
| Memory | nomem | No memory | Free | |
| Memory | mem_report_only | Report only | Free | Reports chat history without summarizing it |

---

### Intent recognition

| Type | Platform | Usage | Pricing | Notes |
|:------:|:-------------:|:----:|:-------:|:---------------------:|
| Intent | intent_llm | API | Based on LLM pricing | General-purpose intent recognition using an LLM |
| Intent | function_call | API | Based on LLM pricing | Uses LLM function calling for fast intent recognition |
| Intent | nointent | No intent recognition | Free | Returns the dialogue response directly |

---

### RAG retrieval-augmented generation

| Type | Platform | Usage | Pricing | Notes |
|:------:|:-------------:|:----:|:-------:|:---------------------:|
| RAG | ragflow | API | Based on tokens used for chunking and indexing | Uses RAGFlow to provide more accurate responses |

---

## Acknowledgements 🙏

| Logo | Item/Company | Annotations |
|:---:|:---:|:---|
| <img src="./docs/images/logo_bailing.png" width="160"> | [Bailing Voice Dialogue Robot](https://github.com/wwbin2017/bailing) | Inspired by [Bailing Voice Dialogue Robot](https://github.com/wwbin2017/bailing) and implemented on that foundation |
| <img src="./docs/images/logo_tenclass.png" width="160"> | [Tenclass](https://www.tenclass.com/) | Thank you to [Tenclass](https://www.tenclass.com/) for establishing standard communication protocols, multi-device compatibility solutions, and high-concurrency practices for the Xiaozhi ecosystem, as well as providing end-to-end technical documentation for this project |
| <img src="./docs/images/logo_xuanfeng.png" width="160"> | [Xuanfeng Technology](https://github.com/Eric0308) | Thank you to [Xuanfeng Technology](https://github.com/Eric0308) for contributing function-calling, MCP communication, and plugin-call implementations that improve IoT device interaction and extensibility through standardized dispatch and dynamic expansion |
| <img src="./docs/images/logo_junsen.png" width="160"> | [huangjunsen](https://github.com/huangjunsen0406) | Thanks to [huangjunsen](https://github.com/huangjunsen0406) for contributing the Smart Control Console Mobile module, which enables efficient cross-platform control and real-time interaction on mobile devices. |
| <img src="./docs/images/logo_huiyuan.png" width="160"> | [UI Design](http://ui.kwd988.net/) | Thank you to [UI Design](http://ui.kwd988.net/) for providing professional visual solutions that bring experience gained from serving more than one thousand companies to this project's product experience |
| <img src="./docs/images/logo_qinren.png" width="160"> | [Qinren Information Technology](https://www.029app.com/) | Thank you to [Qinren Information Technology](https://www.029app.com/) for refining this project's visual system and ensuring consistency and extensibility across multiple application scenarios |
| <img src="./docs/images/logo_contributors.png" width="160"> | [Code contributors](https://github.com/xinnan-tech/xiaozhi-esp32-server/graphs/contributors) | Thank you to [all code contributors](https://github.com/xinnan-tech/xiaozhi-esp32-server/graphs/contributors); your work makes the project more robust and powerful. |


<a href="https://www.star-history.com/?repos=xinnan-tech%2Fxiaozhi-esp32-server&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=xinnan-tech/xiaozhi-esp32-server&type=date&theme=dark&legend=top-left&sealed_token=cQovHKgZjqEnQ-svfYfN392irNvGuq-6pyv4cA8nd2jQEhQLz1ETV4YHTVk2UZyLMFbCQuZA7jduRh3YbeK5WPYaRLrfmIimGQa3lram652jJL9oQk-UuSZA5H6L4dPIhZc8KCc-Ur_UAUNbly7TePpnTR2otGknBLCOjOliD4fk1st6z7tPEDVjSRx5" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=xinnan-tech/xiaozhi-esp32-server&type=date&legend=top-left&sealed_token=cQovHKgZjqEnQ-svfYfN392irNvGuq-6pyv4cA8nd2jQEhQLz1ETV4YHTVk2UZyLMFbCQuZA7jduRh3YbeK5WPYaRLrfmIimGQa3lram652jJL9oQk-UuSZA5H6L4dPIhZc8KCc-Ur_UAUNbly7TePpnTR2otGknBLCOjOliD4fk1st6z7tPEDVjSRx5" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=xinnan-tech/xiaozhi-esp32-server&type=date&legend=top-left&sealed_token=cQovHKgZjqEnQ-svfYfN392irNvGuq-6pyv4cA8nd2jQEhQLz1ETV4YHTVk2UZyLMFbCQuZA7jduRh3YbeK5WPYaRLrfmIimGQa3lram652jJL9oQk-UuSZA5H6L4dPIhZc8KCc-Ur_UAUNbly7TePpnTR2otGknBLCOjOliD4fk1st6z7tPEDVjSRx5" />
 </picture>
</a>