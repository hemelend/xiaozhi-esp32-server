# Enable Vision Models

This guide covers enabling a vision-language model (VLLM) in both single-module and full-module deployments.

## Prerequisites

- A camera supported by the device firmware. Check the [xiaozhi-esp32 repository](https://github.com/78/xiaozhi-esp32) for supported hardware.
- Firmware version `1.6.6` or later.
- A working voice conversation setup.

## Single-module deployment

### 1. Check network access

Vision requests use port `8003`. If you run the server with Docker, make sure port `8003` is published in `docker-compose.yml`. If you run from source, allow this port through the firewall.

### 2. Select and configure a vision model

Edit `data/.config.yaml` and select a VLLM that supports the OpenAI-compatible API. This example uses `ChatGLMVLLM`:

```yaml
selected_module:
  VAD: ..
  ASR: ..
  LLM: ..
  VLLM: ChatGLMVLLM
  TTS: ..
  Memory: ..
  Intent: ..

VLLM:
  ChatGLMVLLM:
    api_key: <your-api-key>
```

Create an API key from the [Zhipu AI console](https://bigmodel.cn/usercenter/proj-mgmt/apikeys) and replace `<your-api-key>`. If this model is already configured, verify that the key is valid.

### 3. Restart the server

For a source deployment, start the server:

```bash
python app.py
```

For a Docker deployment, restart the container:

```bash
docker restart xiaozhi-esp32-server
```

The startup logs should include the vision endpoint, for example:

```text
Vision endpoint: http://192.168.4.7:8003/mcp/vision/explain
WebSocket address: ws://192.168.4.7:8000/xiaozhi/v1/
The address above uses the WebSocket protocol; do not open it in a browser.
To test WebSocket, start the digital-human module and use a browser for interactive testing.
```

Check that the vision endpoint is reachable:

```bash
curl -i http://<HOST_IP>:8003/mcp/vision/explain
```

A healthy service responds with a message similar to:

```text
MCP Vision API is running. Vision endpoint: http://<HOST_IP>:8003/mcp/vision/explain
```

For a deployment accessed over a network, set `server.vision_explain` in `data/.config.yaml` to an address the device can reach. Do not use a container-only or loopback address:

```yaml
server:
  vision_explain: http://<PUBLIC_HOST>:8003/mcp/vision/explain
```

For example:

```yaml
server:
  vision_explain: http://111.111.111.111:8003/mcp/vision/explain
```

Once the endpoint is reachable from the device, continue to the device test below.

### 4. Test with the device

Ask the device to open the camera and describe what it sees. Check the `xiaozhi-server` logs for errors.

## Full-module deployment

### 1. Check network access

Vision requests use port `8003`. For Docker, verify that `docker-compose_all.yml` publishes this port. For a source deployment, allow port `8003` through the firewall.

### 2. Verify the configuration

Check that `data/.config.yaml` is based on `data/config_from_api.yaml` and includes the required settings.

### 3. Configure the VLLM in the Smart Console

Create or reuse an API key from the [Zhipu AI console](https://bigmodel.cn/usercenter/proj-mgmt/apikeys). In the Smart Console:

1. Open **Model Configuration** and select **Vision-Language Models**.
2. Edit `VLLM_ChatGLMVLLM`, enter the key in **API Key**, and save.
3. Open **Agent Configuration** and edit the agent assigned to the device.
4. Select the vision model under **Vision-Language Model (VLLM)** and save.

### 4. Restart and verify the server

For a source deployment, run `python app.py`. For Docker, restart the server container:

```bash
docker restart xiaozhi-esp32-server
```

Confirm that the startup logs show the vision endpoint and that it is reachable:

```bash
curl -i http://<HOST_IP>:8003/mcp/vision/explain
```

If the server is accessed over a network, configure `server.vision_explain` with a host address reachable by the device, as shown in the single-module instructions.

### 5. Test with the device

Ask the device to open its camera and describe what it sees. Check the server logs if the request fails.
