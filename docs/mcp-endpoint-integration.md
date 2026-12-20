# Connect an MCP Endpoint

This guide uses the MCP calculator service as an example. Before continuing, enable an MCP endpoint for your Xiaozhi deployment using the [MCP endpoint deployment guide](./mcp-endpoint-enable.md).

## Get the MCP endpoint URL

### Full-module deployment

In the Smart Console, open **Agent Management**, edit the agent, and find its MCP endpoint address in the function settings. Copy the full URL; you will need it below.

### Single-module deployment

Set the endpoint in `data/.config.yaml` as described in the [MCP endpoint deployment guide](./mcp-endpoint-enable.md). After restarting the server, confirm the endpoint appears in the startup logs.

## 1. Download the calculator example

Open the [MCP calculator repository](https://github.com/78/mcp-calculator) and download the source archive. Extract it and rename the directory to `mcp-calculator`.

In a terminal, install the example's dependencies:

```bash
cd mcp-calculator

conda remove -n mcp-calculator --all -y
conda create -n mcp-calculator python=3.10 -y
conda activate mcp-calculator

pip install -r requirements.txt
```

## 2. Start the calculator

Set `MCP_ENDPOINT` to the URL copied from the Smart Console or server configuration:

```bash
export MCP_ENDPOINT="ws://<HOST_IP>:8004/mcp_endpoint/mcp/?token=<TOKEN>"
```

Start the calculator MCP service:

```bash
python mcp_pipe.py calculator.py
```

## 3. Verify the connection

### Full-module deployment

Return to the Smart Console and refresh the MCP endpoint status. The calculator's tools should appear in the tool list.

### Single-module deployment

Reconnect a device and check the server logs. A successful connection lists the MCP endpoint server and the available tools, including `calculator`.

Once `calculator` appears in the supported function list, Xiaozhi can select it when handling a calculation request.
