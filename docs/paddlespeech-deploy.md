# Integrate PaddleSpeech TTS

PaddleSpeech provides local, offline speech synthesis. As of September 25, 2025, its default model is intended for Chinese and does not support English pronunciation. Use or train a suitable model if you need English output.

## Requirements

- Windows, Linux, or WSL 2
- Python 3.9 or later (check the [Paddle installation guide](https://www.paddlepaddle.org.cn/install) for the version supported by your platform)
- Conda or `venv`
- PaddlePaddle and PaddleSpeech

## 1. Install and start PaddleSpeech

Clone the PaddleSpeech repository and create an environment:

```bash
git clone https://github.com/PaddlePaddle/PaddleSpeech.git
conda create -n paddle_env python=3.10 -y
conda activate paddle_env
```

Install the PaddlePaddle version recommended for your CPU/GPU from the [official installation guide](https://www.paddlepaddle.org.cn/install). Then install PaddleSpeech:

```bash
cd PaddleSpeech
pip install pytest-runner -i https://pypi.tuna.tsinghua.edu.cn/simple
pip install paddlepaddle -i https://mirror.baidu.com/pypi/simple
pip install paddlespeech -i https://pypi.tuna.tsinghua.edu.cn/simple
```

Download a model and verify the installation:

```bash
paddlespeech tts --input "Hello, this is a test."
```

The model is downloaded to the local `.paddlespeech/models` cache.

## 2. Configure and start the streaming TTS service

Edit `demos/streaming_tts_server/conf/tts_online_application.yaml` (use forward slashes on Linux and WSL). Set `protocol` to `websocket`.

Start the server using the configuration file in your checkout:

```bash
paddlespeech_server start --config_file ./demos/streaming_tts_server/conf/tts_online_application.yaml
```

The official project also documents this command:

```bash
paddlespeech_server start --config_file ./conf/tts_online_application.yaml
```

Use the path that matches the configuration file in your installation. The service should report that Uvicorn is listening on port `8092`.

## 3. Configure Xiaozhi

Create `main/xiaozhi-server/data/.config.yaml` if it does not exist. For a single-module deployment, add:

```yaml
selected_module:
  TTS: PaddleSpeechTTS

TTS:
  PaddleSpeechTTS:
    type: paddle_speech
    protocol: websocket
    url: ws://127.0.0.1:8092/paddlespeech/tts/streaming
    spk_id: 0
    speed: 1.0
    volume: 1.0
    save_path:
```

The service uses a fixed sample rate of `24000`; no sample-rate setting is needed here.

## 4. Start and test Xiaozhi

Use a separate Conda environment for Xiaozhi. The project's dependencies may differ from PaddleSpeech's:

```bash
conda create -n xiaozhi-esp32-server python=3.10 -y
conda activate xiaozhi-esp32-server
cd main/xiaozhi-server
pip install -r requirements.txt
python app.py
```

In another terminal, start the digital-human test page from the repository root:

```bash
cd main/digital-human
python start.py
```

Open [http://127.0.0.1:8006/index.html](http://127.0.0.1:8006/index.html), connect, and send a message. The PaddleSpeech terminal should show an accepted WebSocket connection and TTS output. The example text below is Chinese because it is a sample utterance from the default Chinese model:

```text
INFO:     127.0.0.1:44312 - "WebSocket /paddlespeech/tts/streaming" [accepted]
INFO:     connection open
[2025-08-07 11:16:33,355] [INFO] - sentence: 哈哈，怎么突然找我聊天啦？
[2025-08-07 11:16:33,356] [INFO] - The duration of audio is: 2.4625 s
[2025-08-07 11:16:33,356] [INFO] - First response time: 0.1143 s
[2025-08-07 11:16:33,356] [INFO] - Final response time: 0.4778 s
INFO:     connection closed
```
