# Build the ESP32 Firmware

## Step 1: Prepare the OTA address

Starting with project version 0.3.12, both single-module and full-module deployments provide an OTA address. The address differs by deployment type.

### Single-module deployment

Open the OTA address in a browser, for example:

```text
http://192.168.1.25:8003/xiaozhi/ota/
```

If the page says “OTA interface is working” and shows the WebSocket address sent to the device, such as `ws://xxx:8000/xiaozhi/v1/`, open `index.html` in the `digital-human` module and verify that it connects and that the OTA page returns the WebSocket address.

If the page cannot be reached, update `server.websocket` in `.config.yaml`, restart the service, and retry until `index.html` works.

### Full-module deployment

Open the OTA address in a browser, for example:

```text
http://192.168.1.25:8002/xiaozhi/ota/
```

If the page says “OTA interface is working, WebSocket connections: X,” continue to the next step.

If it says “OTA interface is not working properly,” configure `server.websocket` in the control panel:

1. Sign in to the control panel as a super administrator.
2. Open **Parameter Management**.
3. Find `server.websocket` and enter the WebSocket address:

```text
ws://192.168.1.25:8000/xiaozhi/v1/
```

Refresh the OTA page. If it does not work, verify that WebSocket is running and that the address is correct.

## Step 2: Configure the environment

First, configure the ESP-IDF environment by following [Windows: Build ESP-IDF 5.3.2 and the Xiaozhi development environment](https://icnynnzcwou8.feishu.cn/wiki/JEYDwTTALi5s2zkGlFGcDiRknXf).

## Step 3: Download the firmware source

Download the [xiaozhi-esp32 project source](https://github.com/78/xiaozhi-esp32).

Open `xiaozhi-esp32/main/Kconfig.projbuild`.

## Step 4: Change the OTA address

Find the `OTA_URL` `default` value and replace `https://api.tenclass.net/xiaozhi/ota/` with your OTA address. For example:

```text
http://192.168.1.25:8002/xiaozhi/ota/
```

Before:

```text
config OTA_URL
    string "Default OTA URL"
    default "https://api.tenclass.net/xiaozhi/ota/"
    help
        The application will access this URL to check for new firmwares and server address.
```

After:

```text
config OTA_URL
    string "Default OTA URL"
    default "http://192.168.1.25:8002/xiaozhi/ota/"
    help
        The application will access this URL to check for new firmwares and server address.
```

## Step 5: Set the build parameters

From the `xiaozhi-esp32` repository root, run:

```bash
cd xiaozhi-esp32
idf.py set-target esp32s3
idf.py menuconfig
```

The example uses ESP32-S3. Replace `esp32s3` with the target board model if needed.

In menuconfig, open **Xiaozhi Assistant** and set `BOARD_TYPE` to the exact board type. Save and exit.

## Step 6: Build the firmware

```bash
idf.py build
```

## Step 7: Package the binary

```bash
cd scripts
python release.py
```

After the command completes, `merged-binary.bin` is generated in `build`. This file is used to flash the device.

If the packaging command reports a `zip`-related error, you can generally ignore it. Continue if `build/merged-binary.bin` was generated.

## Step 8: Flash the firmware

Connect the ESP32 to your computer and open [ESP Launchpad](https://espressif.github.io/esp-launchpad/) in Chrome.

Follow [Flash tools / browser flashing](https://ccnphfhqs21z.feishu.cn/wiki/Zpz4wXBtdimBrLk25WdcXzxcnNS). Start with **Mode 2: ESP-Launchpad Browser Web Flashing**, then continue from **3. Flash / Download to Development Board**.

After flashing and connecting to the network, wake the device and inspect the server logs.

## Common problems

- [Why is speech sometimes recognized as Korean, Japanese, or English?](./FAQ.md)
- [Why does TTS report “TTS Job Error File does not exist”?](./FAQ.md)
- [Why does TTS always fail or time out?](./FAQ.md)
- [Why does Wi-Fi connect to a self-hosted server but 4G mode does not match?](./FAQ.md)
- [How do I reduce dialogue response latency?](./FAQ.md)
- [Why does Xiaozhi interrupt me before I finish speaking?](./FAQ.md)
- [How do I control lights, air conditioners, or remote switches with Xiaozhi?](./FAQ.md)
