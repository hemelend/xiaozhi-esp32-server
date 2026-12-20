# MQTT Gateway Integration

This project can connect ESP32 devices to the server through the [xiaozhi-mqtt-gateway](https://github.com/78/xiaozhi-mqtt-gateway). The gateway provides MQTT over TCP and device-to-device communication over UDP.

This guide covers deploying the gateway, configuring a full-module deployment, and configuring a single-module server.

## Prerequisites

The gateway connects to the server's WebSocket endpoint. Add `?from=mqtt_gateway` to the normal WebSocket URL.

For a source deployment:

```text
ws://127.0.0.1:8000/xiaozhi/v1/?from=mqtt_gateway
```

For a Docker deployment, replace the host address with the server's LAN IP:

```text
ws://<HOST_LAN_IP>:8000/xiaozhi/v1/?from=mqtt_gateway
```

Open the following ports on the server:

| Port | Protocol | Purpose |
|---|---|---|
| `1883` | TCP | MQTT |
| `8884` | UDP | Device-to-device data |
| `8007` | TCP | Gateway management API |

## 1. Deploy the MQTT gateway

Clone the gateway repository and install its dependencies:

```bash
git clone https://ghfast.top/https://github.com/xinnan-tech/xiaozhi-mqtt-gateway.git
cd xiaozhi-mqtt-gateway
npm install
npm install -g pm2
cp config/mqtt.json.example config/mqtt.json
```

Edit `config/mqtt.json` and set `production.chat_servers` to the WebSocket URL from the prerequisites section. For example:

```json
{
  "production": {
    "chat_servers": [
      "ws://127.0.0.1:8000/xiaozhi/v1/?from=mqtt_gateway"
    ]
  },
  "debug": false,
  "max_mqtt_payload_size": 8192,
  "mcp_client": {
    "capabilities": {},
    "client_info": {
      "name": "xiaozhi-mqtt-client",
      "version": "1.0.0"
    },
    "max_tools_count": 128
  }
}
```

Create a `.env` file in the repository root:

```dotenv
PUBLIC_IP=<your-public-ip-or-hostname>
MQTT_PORT=1883
UDP_PORT=8884
API_PORT=8007
MQTT_SIGNATURE_KEY=<long-random-key>
SERVER_SECRET=<server-secret>
```

Use the public IP address or hostname reachable by the device for `PUBLIC_IP`. Set `MQTT_SIGNATURE_KEY` to a strong, unique value; do not use a default or easily guessed value.

`SERVER_SECRET` is used to authenticate the WebSocket connection. For a full-module deployment with `server.auth.enabled: true`, it must match the Smart Console's `server.secret`. For a single-module deployment with authentication enabled, it must match `server.auth_key` in `data/.config.yaml`.

Start the gateway and view its logs:

```bash
pm2 start ecosystem.config.js
pm2 logs xz-mqtt
```

The logs should show that the MQTT and UDP listeners have started. To restart the gateway:

```bash
pm2 restart xz-mqtt
```

## 2. Configure a full-module deployment

The Smart Console version must be `0.7.7` or later. In **Parameter Management**, set:

| Parameter | Value |
|---|---|
| `server.mqtt_gateway` | `<PUBLIC_IP>:<MQTT_PORT>` |
| `server.mqtt_signature_key` | The value of `MQTT_SIGNATURE_KEY` from `.env` |
| `server.udp_gateway` | `<PUBLIC_IP>:<UDP_PORT>` |
| `server.mqtt_manager_api` | `<PUBLIC_IP>:<API_PORT>` |

For example, with `192.168.0.7` as the public/reachable address, the endpoint values are `192.168.0.7:1883`, `192.168.0.7:8884`, and `192.168.0.7:8007`.

Verify that the OTA endpoint returns MQTT settings:

```bash
curl 'http://localhost:8002/xiaozhi/ota/' \
  -H 'Content-Type: application/json' \
  -H 'Client-Id: 7b94d69a-9808-4c59-9c9b-704333b38aff' \
  -H 'Device-Id: 11:22:33:44:55:66' \
  --data-raw $'{\n  "application": {"version": "1.0.1", "elf_sha256": "1"},\n  "board": {"mac": "11:22:33:44:55:66"}\n}'
```

The JSON response should contain an `mqtt` object. Because the device obtains its MQTT settings from the OTA endpoint, make sure that endpoint is reachable from the device. Restart the device after updating the settings, then check the gateway logs for a successful connection.

## 3. Configure a single-module deployment

In `data/.config.yaml`, set the gateway addresses under `server`:

```yaml
server:
  mqtt_gateway: "<PUBLIC_IP>:1883"
  mqtt_signature_key: "<MQTT_SIGNATURE_KEY>"
  udp_gateway: "<PUBLIC_IP>:8884"
```

If authentication is enabled, set `server.auth_key` to the same value as `SERVER_SECRET` in the gateway's `.env` file.

Verify that the OTA endpoint returns an `mqtt` object, then restart the device and check the gateway logs:

```bash
curl 'http://localhost:8002/xiaozhi/ota/' \
  -H 'Device-Id: 11:22:33:44:55:66' \
  --data-raw $'{\n  "application": {"version": "1.0.1", "elf_sha256": "1"},\n  "board": {"mac": "11:22:33:44:55:66"}\n}'

pm2 logs xz-mqtt
```
