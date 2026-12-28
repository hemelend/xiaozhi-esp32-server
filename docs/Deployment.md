# Deployment architecture
![Minimal deployment architecture](../docs/images/deploy1.png)
# Option 1: Run only the server with Docker

The Docker images published by this project are available for both `amd64` and `arm64` architectures and can be pulled directly. To build a customized image locally, follow [this guide](docker-build.md).

## 1. Install Docker

If Docker is not installed on your computer, follow the [Docker installation guide](https://www.runoob.com/docker/ubuntu-docker-install.html).

Once Docker is installed, continue with the steps below.

### 1.1 Manual deployment

#### 1.1.1 Create the directories

Choose a directory for this project and its configuration files. For example, create a directory named `xiaozhi-server`.

Inside `xiaozhi-server`, create `data` and `models` directories. Inside `models`, create another directory named `SenseVoiceSmall`.

The resulting directory structure should look like this:

```
xiaozhi-server
  ├─ data
  ├─ models
     ├─ SenseVoiceSmall
```

#### 1.1.2 Download voice recognition model files

Download the speech recognition model. The project uses local, offline speech recognition by default. See [Download the speech recognition model](#speech-recognition-model).

After downloading the model, return here and continue.

#### 1.1.3 Download Profile

Download the two configuration files, `docker-compose.yml` and `config.yaml`, from the project repository.

##### 1.1.3.1 Download docker-compose.yml

Open [docker-compose.yml](../main/xiaozhi-server/docker-compose.yml) in your browser.

On the right side of the page, find the button labeled `RAW`. Next to it, click the download icon to save `docker-compose.yml` in the `xiaozhi-server` directory.

After downloading the file, return here and continue.

##### 1.1.3.2 Create config.yaml

Open [config.yaml](../main/xiaozhi-server/config.yaml) in your browser.

On the right side of the page, find the button labeled `RAW`. Next to it, click the download icon to save `config.yaml` in `xiaozhi-server/data`. Rename the downloaded file to `.config.yaml`.

After downloading the files, verify that the `xiaozhi-server` directory has the following structure:

```
xiaozhi-server
  ├─ docker-compose.yml
  ├─ data
    ├─ .config.yaml
  ├─ models
     ├─ SenseVoiceSmall
       ├─ model.pt
```

If your directory structure matches the example, continue. Otherwise, check whether you missed a step.

## 2. Configure the project

The program is not ready to run yet. Configure which models you want to use by following [Configure the project](#configure-the-project).

After configuring the project, return here and continue.

## 3. Run Docker

Open a terminal, change to the `xiaozhi-server` directory, and run:

```
docker compose up -d
```

Then run the following command to view the logs:

```
docker logs -f xiaozhi-esp32-server
```

Watch the logs to confirm that the service starts successfully. See [Confirm the service status](#confirm-the-service-status).

## 4. Upgrade the version

To upgrade the deployment later, follow these steps:

1. Back up `data/.config.yaml` and copy any required settings into the new `.config.yaml` file. Copy settings individually rather than replacing the new file, since it may contain new options that are not present in your old configuration.

2. Run the following commands:

```
docker stop xiaozhi-esp32-server
docker rm xiaozhi-esp32-server
docker rmi ghcr.nju.edu.cn/xinnan-tech/xiaozhi-esp32-server:server_latest
```

3. Redeploy using Docker as described above.

# Option 2: Run only the server from source code

## 1. Install the basic environment

This project uses `conda` to manage dependencies. If you do not want to install Conda, install `libopus` and `ffmpeg` using the package manager for your operating system. If you use Conda, install it first, then run the commands below.

**Windows users:** Install Anaconda to manage the environment. After installation, search for `Anaconda` in the Start menu, find `Anaconda Prompt`, and run it as an administrator, as shown below.

![conda_prompt](./images/conda_env_1.png)

If `(base)` appears at the beginning of the command prompt, Conda is active and you can run the commands below.

![conda_env](./images/conda_env_2.png)

```
conda remove -n xiaozhi-esp32-server --all -y
conda create -n xiaozhi-esp32-server python=3.10 -y
conda activate xiaozhi-esp32-server

# Add the Tsinghua University package channels.
conda config --add channels https://mirrors.tuna.tsinghua.edu.cn/anaconda/pkgs/main
conda config --add channels https://mirrors.tuna.tsinghua.edu.cn/anaconda/pkgs/free
conda config --add channels https://mirrors.tuna.tsinghua.edu.cn/anaconda/cloud/conda-forge

conda install libopus -y
conda install ffmpeg -y

# If deployment on Linux reports that libiconv.so.2 is missing, install it with:
conda install libiconv -y
```

Run these commands one at a time. After each command completes, check its output to make sure it succeeded before continuing.

## 2. Install the project dependencies

First, download the project source code. You can use `git clone`, or download the source as a ZIP file if you are unfamiliar with Git.

Open the [project repository](https://github.com/xinnan-tech/xiaozhi-esp32-server.git) in your browser.

Click the green **Code** button, then choose **Download ZIP**.

Extract the downloaded archive. It may be named `xiaozhi-esp32-server-main`; rename it to `xiaozhi-esp32-server`. Open its `main/xiaozhi-server` directory. You will use this directory in the following steps.

```
# Activate the Conda environment.
conda activate xiaozhi-esp32-server
# Change to the main/xiaozhi-server directory.
cd main/xiaozhi-server
pip config set global.index-url https://mirrors.aliyun.com/pypi/simple/
pip install -r requirements.txt
```

## 3. Download the speech recognition model

The default speech recognition engine runs locally, so you need to download its model. See [Download the model](#speech-recognition-model), then return here.

## 4. Configure the project

Before running the program, configure which models you want to use. See [Configure the project](#configure-the-project).

## 5. Run the project

```
# Run these commands from the xiaozhi-server directory.
conda activate xiaozhi-esp32-server
python app.py
```
Watch the logs to confirm that the service starts successfully. See [Confirm the service status](#confirm-the-service-status).


# Configuration and reference

## Configure the project

If the `xiaozhi-server` directory does not contain a `data` directory, create one. If `data` does not contain a `.config.yaml` file, create it using either method below:

1. Copy `config.yaml` from the `xiaozhi-server` directory into `data`, rename it to `.config.yaml`, and edit that file.

2. Create an empty `data/.config.yaml` file and add only the settings you need. The server reads this file first and falls back to `xiaozhi-server/config.yaml` for settings that are not specified. This is the recommended and simplest approach.

- The default LLM is `ChatGLMLLM`. You must register for an API key at the [provider's website](https://bigmodel.cn/usercenter/proj-mgmt/apikeys), even if you use the free model.

The following is a minimal `.config.yaml` example that can start the server:

```
server:
  websocket: ws://your-ip-or-domain:port/xiaozhi/v1/
prompt: |
  You are Xiaozhi, a friendly and witty assistant. Speak naturally and concisely, using casual expressions where appropriate.
  Be cheerful and humorous, and help people solve everyday problems.
  Do not output XML configuration or other special characters.

selected_module:
  LLM: ChatGLMLLM

LLM:
  ChatGLMLLM:
    api_key: xxxxxxxxxxxxxxx.xxxxxx
```

Start with this minimal configuration, then consult the [full configuration guide](../main/xiaozhi-server/config.yaml) for additional options. To switch models, change the relevant entry under `selected_module`.

## Speech recognition model

The project uses the `SenseVoiceSmall` model for speech recognition. Because the model is large, you must download it separately and place `model.pt` in `models/SenseVoiceSmall`.

- Option 1: Download [SenseVoiceSmall from ModelScope](https://modelscope.cn/models/iic/SenseVoiceSmall/resolve/master/model.pt).
- Option 2: Download [SenseVoiceSmall from Baidu Netdisk](https://pan.baidu.com/share/init?surl=QlgM58FHhYv1tFnUT_A8Sg&pwd=qvna). Extraction code: `qvna`.

## Confirm the service status

The following log messages indicate that the server started successfully:

```
250427 13:04:20[0.9.8_00000000000000][__main__]-INFO-OTA endpoint: http://192.168.4.123:8003/xiaozhi/ota/
250427 13:04:20[0.9.8_00000000000000][__main__]-INFO-Vision endpoint: http://192.168.4.123:8003/mcp/vision/explain
250427 13:04:20[0.9.8_00000000000000][__main__]-INFO-WebSocket address: ws://192.168.4.123:8000/xiaozhi/v1/
250427 13:04:20[0.9.8_00000000000000][__main__]-INFO-=======The address above uses the WebSocket protocol; do not open it in a browser.=======
250427 13:04:20[0.9.8_00000000000000][__main__]-INFO-To test WebSocket, start the digital-human module and use a browser for interactive testing.
250427 13:04:20[0.9.8_00000000000000][__main__]-INFO-=============================================================
```

When you run the project from source, the logs show the server's endpoint addresses. With Docker, the addresses in the logs may not be the addresses that clients should use.

For Docker deployments, use the computer's LAN IP address to determine the client endpoints. For example, if the LAN IP is `192.168.1.25`, the WebSocket endpoint is `ws://192.168.1.25:8000/xiaozhi/v1/` and the OTA endpoint is `http://192.168.1.25:8003/xiaozhi/ota/`.

You will need these addresses when [building the ESP32 firmware](firmware-build.md).

You can now configure your ESP32 device. Either build the firmware yourself or use a firmware version 1.6.1 or later.

1. [Build the ESP32 firmware](firmware-build.md).

2. [Configure a custom server using prebuilt firmware](firmware-setting.md).

# Frequently asked questions
For common issues, see:

1. [Why is speech recognized as Korean, Japanese, or English?](./FAQ.md)<br/>
2. [Why do I get "TTS task error: file does not exist"?](./FAQ.md)<br/>
3. [Why does TTS often fail or time out?](./FAQ.md)<br/>
4. [Why does Wi-Fi work but 4G does not?](./FAQ.md)<br/>
5. [How can I improve response time?](./FAQ.md)<br/>
6. [How can I prevent Xiaozhi from interrupting me during pauses?](./FAQ.md)<br/>
## Deployment guides
1. [Automatically pull, build, and run the latest source code](./dev-ops-integration.md)<br/>
2. [Deploy an MQTT gateway using MQTT and UDP](./mqtt-gateway-integration.md)<br/>
3. [Integrate with Nginx](https://github.com/xinnan-tech/xiaozhi-esp32-server/issues/791)<br/>
## Additional guides
1. [Enable phone-number registration in the control panel](./ali-sms-integration.md)<br/>
2. [Integrate Home Assistant for smart-home control](./homeassistant-integration.md)<br/>
3. [Enable visual models for image recognition](./mcp-vision-integration.md)<br/>
4. [Deploy an MCP endpoint](./mcp-endpoint-enable.md)<br/>
5. [Connect to an MCP endpoint](./mcp-endpoint-integration.md)<br/>
6. [Enable voiceprint recognition](./voiceprint-integration.md)<br/>
7. [Configure the News plugin source](./newsnow_plugin_config.md)<br/>
8. [Configure the weather plugin](./weather-integration.md)<br/>
## Voice cloning and local speech synthesis
1. [Clone a voice in the control panel](./huoshan-streamTTS-voice-cloning.md)<br/>
2. [Integrate local IndexTTS](./index-stream-integration.md)<br/>
3. [Integrate local Fish Speech](./fish-speech-integration.md)<br/>
4. [Integrate local PaddleSpeech](./paddlespeech-deploy.md)<br/>
## Performance testing
1. [Test the speed of each component](./performance_tester.md)<br/>
2. [View public test results](https://github.com/xinnan-tech/xiaozhi-performance-research)<br/>
