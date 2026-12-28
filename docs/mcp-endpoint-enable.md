# Deploy and Configure an MCP Endpoint

This guide covers deploying the MCP endpoint service and connecting it to either a full-module or single-module Xiaozhi deployment.

## 1. Deploy the MCP endpoint service

Download the [MCP endpoint server](https://github.com/xinnan-tech/mcp-endpoint-server) source code. If you download a ZIP archive, extract it and rename the directory to `mcp-endpoint-server`.

The project is easiest to run with Docker. To run it from source instead, follow the [developer instructions](https://github.com/xinnan-tech/mcp-endpoint-server/blob/main/README_dev.md).

From the repository directory, remove any previous container and image, then start the service:

```bash
cd mcp-endpoint-server

docker compose -f docker-compose.yml down
docker stop mcp-endpoint-server
docker rm mcp-endpoint-server
docker rmi ghcr.nju.edu.cn/xinnan-tech/mcp-endpoint-server:latest

docker compose -f docker-compose.yml up -d
docker logs -f mcp-endpoint-server
```

The service prints two endpoint URLs:

```text
Smart Console endpoint: http://<HOST_IP>:8004/mcp_endpoint/health?key=<KEY>
Single-module endpoint: ws://<HOST_IP>:8004/mcp_endpoint/mcp/?token=<TOKEN>
```

Do not expose these URLs or their keys/tokens publicly. When running in Docker, do not use the container's internal IP address. Replace `<HOST_IP>` with the host's reachable LAN address or public hostname. For example, if the host's LAN IP is `192.168.1.25`:

```text
Smart Console endpoint: http://192.168.1.25:8004/mcp_endpoint/health?key=<KEY>
Single-module endpoint: ws://192.168.1.25:8004/mcp_endpoint/mcp/?token=<TOKEN>
```

Open the Smart Console endpoint in a browser to verify that the service is reachable. A successful response resembles:

```json
{"result":{"status":"success","connections":{"tool_connections":0,"robot_connections":0,"total_connections":0}},"error":null,"id":null,"jsonrpc":"2.0"}
```

Keep the appropriate endpoint URL for the next steps.

## 2. Configure a full-module deployment

1. In the Smart Console, open **System Feature Configuration** and enable **MCP Endpoint**. Save the settings.
2. Open **Agent Configuration** and click **Edit Functions** for the agent.
3. Confirm that the MCP endpoint function is available.
4. Open **Parameter Management**, find `server.mcp_endpoint`, and set it to the Smart Console endpoint URL:

   ```text
   http://<HOST_IP>:8004/mcp_endpoint/health?key=<KEY>
   ```

5. Save the parameter. If the endpoint cannot be reached, check the firewall and verify that the host IP and port are correct.

## 3. Configure a single-module deployment

Open `data/.config.yaml`. Add or update the `mcp_endpoint` setting using the single-module WebSocket endpoint:

```yaml
server:
  websocket: ws://<HOST_IP>:8000/xiaozhi/v1/
  http_port: 8002
log:
  log_level: INFO

mcp_endpoint: ws://<HOST_IP>:8004/mcp_endpoint/mcp/?token=<TOKEN>
```

Replace `<HOST_IP>` and `<TOKEN>` with the values from your MCP endpoint service, then restart `xiaozhi-server`.

The startup log should show the MCP endpoint connection and the configured WebSocket address. The WebSocket URL is not a web page; use the digital-human module to test the WebSocket interaction in a browser.
