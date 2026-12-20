# Deployment architecture
![Full-module deployment architecture](../docs/images/deploy2.png)
# Option 1: Run all modules with Docker
Starting with version `0.8.2`, the Docker images published by this project support only `x86` architectures. To deploy on an `arm64` CPU, follow [this guide](docker-build.md) to build an `arm64` image locally.

## 1. Install Docker

If Docker is not installed on your computer, follow the [Docker installation guide](https://www.runoob.com/docker/ubuntu-docker-install.html).

There are two ways to install all modules with Docker: use the [one-click installation script](#11-one-click-installation-script), written by [@VanillaNahida](https://github.com/VanillaNahida), or [install manually](#12-manual-installation) from scratch. The script downloads the required files and configuration for you.



### 1.1 One-click installation script
For a simpler deployment, see the [video tutorial](https://www.bilibili.com/video/BV17bbvzHExd/). The written instructions follow:
> [!NOTE]  
> The one-click deployment script currently supports Ubuntu Server only. Other systems have not been tested and may encounter unexpected issues.

Connect to the server using SSH and run the following command as `root`:
```bash
sudo bash -c "$(wget -qO- https://ghfast.top/https://raw.githubusercontent.com/xinnan-tech/xiaozhi-esp32-server/main/docker-setup.sh)"
```

The script automatically:
> 1. Installs Docker
> 2. Configures a Docker image mirror
> 3. Downloads the required images
> 4. Downloads the speech recognition model
> 5. Guides you through configuring the server
>

After the script finishes, complete the configuration steps described in [4. Start the containers](#4-start-the-containers) and [5. Restart `xiaozhi-esp32-server`](#5-restart-xiaozhi-esp32-server).

### 1.2 Manual installation

#### 1.2.1 Create the directories

After installing Docker, choose a directory for the project and its configuration files. For example, create a directory named `xiaozhi-server`.

Inside `xiaozhi-server`, create `data` and `models` directories. Inside `models`, create another directory named `SenseVoiceSmall`.

The resulting directory structure should look like this:

```
xiaozhi-server
  ├─ data
  ├─ models
     ├─ SenseVoiceSmall
```

#### 1.2.2 Download the speech recognition model

The project uses the `SenseVoiceSmall` model for speech recognition. Download it separately and place `model.pt` in `models/SenseVoiceSmall`.

- Option 1: Download [SenseVoiceSmall from ModelScope](https://modelscope.cn/models/iic/SenseVoiceSmall/resolve/master/model.pt).
- Option 2: Download [SenseVoiceSmall from Baidu Netdisk](https://pan.baidu.com/share/init?surl=QlgM58FHhYv1tFnUT_A8Sg&pwd=qvna). Extraction code: `qvna`.


#### 1.2.3 Download the configuration files

Download `docker-compose_all.yml` and `config_from_api.yaml` from the project repository.

##### 1.2.3.1 Download docker-compose_all.yaml

Open [docker-compose_all.yml](../main/xiaozhi-server/docker-compose_all.yml) in your browser. Click the download icon next to **Raw** and save the file in `xiaozhi-server`.

Alternatively, run:

```bash
wget https://raw.githubusercontent.com/xinnan-tech/xiaozhi-esp32-server/refs/heads/main/main/xiaozhi-server/docker-compose_all.yml
```

##### 1.2.3.2 Download config_from_api.yaml

Open [config_from_api.yaml](../main/xiaozhi-server/config_from_api.yaml) in your browser. Download the file to `xiaozhi-server/data` and rename it to `.config.yaml`.

Alternatively, download the file directly:

```bash
wget https://raw.githubusercontent.com/xinnan-tech/xiaozhi-esp32-server/refs/heads/main/main/xiaozhi-server/config_from_api.yaml
```

Verify that the directory structure looks like this:

```
xiaozhi-server
  ├─ docker-compose_all.yml
  ├─ data
    ├─ .config.yaml
  ├─ models
     ├─ SenseVoiceSmall
       ├─ model.pt
```

If your directory structure matches the example, continue. Otherwise, check whether you missed a step.

## 2. Back up your data

If you have previously used the Smart Console and saved important settings there, copy those settings before upgrading. The upgrade may overwrite the existing data.

## 3. Remove old containers and images

Open a terminal in the `xiaozhi-server` directory and run:

```
docker compose -f docker-compose_all.yml down

docker stop xiaozhi-esp32-server
docker rm xiaozhi-esp32-server

docker stop xiaozhi-esp32-server-web
docker rm xiaozhi-esp32-server-web

docker stop xiaozhi-esp32-server-db
docker rm xiaozhi-esp32-server-db

docker stop xiaozhi-esp32-server-redis
docker rm xiaozhi-esp32-server-redis

docker rmi ghcr.nju.edu.cn/xinnan-tech/xiaozhi-esp32-server:server_latest
docker rmi ghcr.nju.edu.cn/xinnan-tech/xiaozhi-esp32-server:web_latest
```

## 4. Start the containers

Start the containers with:

```
docker compose -f docker-compose_all.yml up -d
```

Then check the logs:

```
docker logs -f xiaozhi-esp32-server-web
```

The Smart Console is running when the startup messages below appear:

```
2025-xx-xx 22:11:12.445 [main] INFO  c.a.d.s.b.a.DruidDataSourceAutoConfigure - Init DruidDataSource
2025-xx-xx 21:28:53.873 [main] INFO  xiaozhi.AdminApplication - Started AdminApplication in 16.057 seconds (process running for 17.941)
http://localhost:8002/xiaozhi/doc.html
```

At this point, the Smart Console should be running. If the `xiaozhi-esp32-server` container reports an error on port `8000`, you can ignore it for now.

Open the Smart Console at [http://127.0.0.1:8002](http://127.0.0.1:8002) and register the first user. The first user becomes the super administrator; subsequent users are regular users. Regular users can bind devices and configure agents, while super administrators can also manage models, users, and system parameters.

Complete the following three configuration steps:

### Step 1: Configure the server secret

Sign in to the Smart Console as the super administrator. Open **Parameter Management**, find the `server.secret` parameter, and copy its value.

The `server.secret` value is required for the server to connect to `manager-api`. It is generated automatically when the manager module is first deployed.

Open `data/.config.yaml` in the `xiaozhi-server` directory and set the `secret` field to the value you copied:

```
manager-api:
  url:  http://127.0.0.1:8002/xiaozhi
  secret: <your-server-secret>
```

For a Docker deployment, set `url` to `http://xiaozhi-esp32-server-web:8002/xiaozhi`. The result should look like this:
```
manager-api:
  url: http://xiaozhi-esp32-server-web:8002/xiaozhi
  secret: 12345678-xxxx-xxxx-xxxx-123456789000
```

Save the file, then continue with the next step.

### Step 2: Configure an LLM

Sign in to the Smart Console as the super administrator. Open **Model Configuration**, select **Large Language Model** in the sidebar, and edit the first Zhipu AI entry. Enter your Zhipu AI API key in the **API Key** field and save.

## 5. Restart `xiaozhi-esp32-server`

Open a terminal and restart the server container:
```
docker restart xiaozhi-esp32-server
docker logs -f xiaozhi-esp32-server
```
The following log messages indicate that the server started successfully:

```
25-02-23 12:01:09[core.websocket_server] - INFO - WebSocket address: ws://xxx.xx.xx.xx:8000/xiaozhi/v1/
25-02-23 12:01:09[core.websocket_server] - INFO - The address above uses the WebSocket protocol; do not open it in a browser.
25-02-23 12:01:09[core.websocket_server] - INFO - To test WebSocket, start the digital-human module and use a browser for interactive testing.
25-02-23 12:01:09[core.websocket_server] - INFO - =======================================================
```

For a full-module deployment, configure these endpoints on your ESP32 device:

OTA endpoint:
```
http://<LAN_IP>:8002/xiaozhi/ota/
```

WebSocket endpoint:
```
ws://<LAN_IP>:8000/xiaozhi/v1/
```

### Step 3: Configure the device endpoints

Sign in as the super administrator, open **Parameter Management**, find `server.websocket`, and enter your WebSocket endpoint.

Find `server.ota` and enter your OTA endpoint.

You can now connect an ESP32 device using firmware you built yourself or prebuilt firmware version 1.6.1 or later:

1. [Build the ESP32 firmware](firmware-build.md).

2. [Configure a custom server with prebuilt firmware](firmware-setting.md).


# Option 2: Run all modules from source

## 1. Install MySQL

If MySQL is already installed, create the `xiaozhi_esp32_server` database:

```sql
CREATE DATABASE xiaozhi_esp32_server CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

If MySQL is not installed, you can run it in Docker:

```
docker run --name xiaozhi-esp32-server-db -e MYSQL_ROOT_PASSWORD=123456 -p 3306:3306 -e MYSQL_DATABASE=xiaozhi_esp32_server -e MYSQL_INITDB_ARGS="--character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci" -e TZ=Asia/Shanghai -d mysql:latest
```

## 2. Install Redis

If Redis is not installed, you can run it in Docker:

```
docker run --name xiaozhi-esp32-server-redis -d -p 6379:6379 redis
```

## 3. Run `manager-api`

1. Install JDK 21 and configure the `JAVA_HOME` environment variable.

2. Install Maven and configure its environment variables.

3. Install the Java extensions in Visual Studio Code.

4. Open the `manager-api` module in Visual Studio Code.

Edit `src/main/resources/application-dev.yml` and configure the database credentials:

```
spring:
  datasource:
    username: root
    password: 123456
```
In the same file, configure the Redis connection:
```
spring:
    data:
      redis:
        host: localhost
        port: 6379
        password:
        database: 0
```

5. Start the application.

This is a Spring Boot application. Run the `main` method in `AdminApplication.java`:

```
src/main/java/xiaozhi/AdminApplication.java
```

The `manager-api` is running when the startup messages below appear:

```
2025-xx-xx 22:11:12.445 [main] INFO  c.a.d.s.b.a.DruidDataSourceAutoConfigure - Init DruidDataSource
2025-xx-xx 21:28:53.873 [main] INFO  xiaozhi.AdminApplication - Started AdminApplication in 16.057 seconds (process running for 17.941)
http://localhost:8002/xiaozhi/doc.html
```

## 4. Run `manager-web`

1. Install Node.js.

2. Open the `manager-web` module in Visual Studio Code.

Open a terminal in the `manager-web` directory and install the dependencies:

```
npm install
```
Start the development server:
```
npm run serve
```

If `manager-api` is not available at `http://localhost:8002`, update the API URL in `main/manager-web/.env.development`.

After the application starts, open the Smart Console at [http://127.0.0.1:8001](http://127.0.0.1:8001) and register the first user. The first user becomes the super administrator; subsequent users are regular users. Regular users can bind devices and configure agents, while super administrators can also manage models, users, and system parameters.

To enable LLM responses, sign in as the super administrator, open **Model Configuration** > **Large Language Model**, edit the first Zhipu AI entry, enter your API key, and save.

## 5. Set up the Python environment

This project uses Conda to manage dependencies. If you do not want to install Conda, install `libopus` and `ffmpeg` using your operating system's package manager.

**Windows:** Install Anaconda, then search for **Anaconda Prompt** in the Start menu and run it as an administrator.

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

# If Linux reports that libiconv.so.2 is missing, install it with:
conda install libiconv -y
```

Run these commands one at a time. Check the output after each command to make sure it succeeded before continuing.

## 6. Install the project dependencies

Download the project source. You can use `git clone` or download a ZIP archive if you are unfamiliar with Git.

Open the [project repository](https://github.com/xinnan-tech/xiaozhi-esp32-server.git).

Click the green **Code** button and select **Download ZIP**. Extract the archive, rename the resulting folder to `xiaozhi-esp32-server`, then open `main/xiaozhi-server`.

```
# Activate the Conda environment.
conda activate xiaozhi-esp32-server
# Change to the main/xiaozhi-server directory.
cd main/xiaozhi-server
pip config set global.index-url https://mirrors.aliyun.com/pypi/simple/
pip install -r requirements.txt
```

### 7. Download the speech recognition model

The project uses the `SenseVoiceSmall` model for speech recognition. Download it separately and place `model.pt` in `models/SenseVoiceSmall`.

- Option 1: Download [SenseVoiceSmall from ModelScope](https://modelscope.cn/models/iic/SenseVoiceSmall/resolve/master/model.pt).
- Option 2: Download [SenseVoiceSmall from Baidu Netdisk](https://pan.baidu.com/share/init?surl=QlgM58FHhYv1tFnUT_A8Sg&pwd=qvna). Extraction code: `qvna`.

## 8. Configure the project

Sign in to the Smart Console as the super administrator. Open **Parameter Management**, find the `server.secret` parameter, and copy its value.

The `server.secret` value is required for the server to connect to `manager-api`. It is generated automatically when the manager module is first deployed.

If `xiaozhi-server` does not contain a `data` directory, create one. If `data` does not contain `.config.yaml`, copy `config_from_api.yaml` into it and rename the copy to `.config.yaml`.

Open `data/.config.yaml` and set the `secret` field to the value you copied:

```
manager-api:
  url: http://127.0.0.1:8002/xiaozhi
  secret: <your-server-secret>
```

For a source deployment, use `http://127.0.0.1:8002/xiaozhi` for the URL. The configuration should look like this:
```
manager-api:
  url: http://127.0.0.1:8002/xiaozhi
  secret: 12345678-xxxx-xxxx-xxxx-123456789000
```

## 9. Run the project

```
# Run these commands from the xiaozhi-server directory.
conda activate xiaozhi-esp32-server
python app.py
```

The following log messages indicate that the service started successfully:

```
25-02-23 12:01:09[core.websocket_server] - INFO - Server is running at ws://xxx.xx.xx.xx:8000/xiaozhi/v1/
25-02-23 12:01:09[core.websocket_server] - INFO - The address above uses the WebSocket protocol; do not open it in a browser.
25-02-23 12:01:09[core.websocket_server] - INFO - To test WebSocket, start the digital-human module and use a browser for interactive testing.
25-02-23 12:01:09[core.websocket_server] - INFO - =======================================================
```

For a full-module deployment, configure the following two endpoints on your ESP32 device:

OTA endpoint:
```
http://<LAN_IP>:8002/xiaozhi/ota/
```

WebSocket endpoint:
```
ws://<LAN_IP>:8000/xiaozhi/v1/
```

Save both endpoints in the Smart Console. They are used to provide the WebSocket address and enable automatic firmware updates.

1. Sign in as the super administrator, open **Parameter Management**, find `server.websocket`, and enter your WebSocket endpoint.

2. Find `server.ota` and enter your OTA endpoint.


You can now connect an ESP32 device using firmware you built yourself or prebuilt firmware version 1.6.1 or later:

1. [Build the ESP32 firmware](firmware-build.md).

2. [Configure a custom server with prebuilt firmware](firmware-setting.md).

# Common questions and related guides

For common issues, see the [FAQ](./FAQ.md). Additional deployment and integration guides:

## Deployment
- [Automatically pull, build, and run the latest source code](./dev-ops-integration.md)
- [Deploy an MQTT gateway using MQTT and UDP](./mqtt-gateway-integration.md)
- [Integrate with Nginx](https://github.com/xinnan-tech/xiaozhi-esp32-server/issues/791)

## Integrations
- [Enable phone-number registration in the control panel](./ali-sms-integration.md)
- [Integrate Home Assistant for smart-home control](./homeassistant-integration.md)
- [Enable visual models for image recognition](./mcp-vision-integration.md)
- [Deploy an MCP endpoint](./mcp-endpoint-enable.md)
- [Connect to an MCP endpoint](./mcp-endpoint-integration.md)
- [Enable voiceprint recognition](./voiceprint-integration.md)
- [Configure the News plugin source](./newsnow_plugin_config.md)
- [Configure the weather plugin](./weather-integration.md)

## Voice cloning and local speech synthesis
- [Clone a voice in the control panel](./huoshan-streamTTS-voice-cloning.md)
- [Integrate local IndexTTS](./index-stream-integration.md)
- [Integrate local Fish Speech](./fish-speech-integration.md)
- [Integrate local PaddleSpeech](./paddlespeech-deploy.md)

## Performance testing
- [Test the speed of each component](./performance_tester.md)
- [View public test results](https://github.com/xinnan-tech/xiaozhi-performance-research)
