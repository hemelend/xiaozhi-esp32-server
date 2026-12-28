# Xiaozhi ESP32: Home Assistant Integration

[TOC]

-----

## Introduction

This guide explains how to connect Xiaozhi ESP32 devices to Home Assistant.

## Prerequisites

- Home Assistant is installed and configured.
- The selected model supports function calling. This example uses the free ChatGLM model.

## Before you start

### 1. Find the Home Assistant address

Open the Home Assistant web interface. For example, the HA address in this guide is `192.168.4.7`, using the default port `8123`:

```text
http://192.168.4.7:8123
```

To find the local HA address when both xiaozhi-esp32-server and Home Assistant are on the same local network:

1. Open the Home Assistant frontend.
2. Click **Settings** → **System** → **Network** in the lower-left area.
3. Scroll to **Home Assistant website**.
4. In **Local Network**, click the eye icon to reveal the IP address and network interface, or click **Copy link** to copy the address.

![image-20250504051716417](images/image-ha-integration-01.png)

If you use a public Home Assistant address or `homeassistant.local`, you can also open it directly:

```text
http://homeassistant.local:8123
```

### 2. Create a Home Assistant access token

1. Sign in to Home Assistant.
2. Click **Profile** in the lower-left menu.
3. Open **Security** in the navigation bar.
4. Scroll to **Long-Lived Access Tokens**.
5. Create and copy a token. This value is shown only once.

## Method 1: Use the Xiaozhi community Home Assistant function

### Behavior

- After adding or changing devices in Home Assistant, restart `xiaozhi-esp32-server` to refresh the device list.
- Configure the **Xiaomi Home** integration and import Xiaomi devices into Home Assistant.
- Keep the xiaozhi-esp32-server control panel running.
- In this example, the control panel and Home Assistant run on the same machine. The control panel is available at:

  ```text
  http://192.168.4.7:8002
  ```

### Configuration

#### 1. Build the entity list

1. Sign in to Home Assistant.
2. Open **Settings** → **Devices & services**.
3. Open **Entities**.
4. Search for the switches or devices you want to control.
5. Open an entity and test its on/off control to verify that it works.
6. Open the entity settings and copy its **Entity ID**.

Use one row per entity:

```text
Location,Device name,entity_id;
```

For example:

```text
Office,Toy lamp,switch.cuco_cn_460494544_cp1_on_p_2_1;
```

The location and device names are sample labels. Replace them with names that match how you refer to your devices.

For multiple devices:

```text
Office,Toy lamp,switch.cuco_cn_460494544_cp1_on_p_2_1;
Office,Desk lamp,switch.iot_cn_831898993_socn1_on_p_2_1;
```

The entity IDs must remain exact. Save this complete device-list string because it is used in the next step.

#### 2. Configure the control panel

1. Sign in to the control panel with an administrator account.
2. Open **Agent Management**, select an agent, and click **Configure Roles**.
3. Set intent recognition to **External Large Model** or **Large Model Autonomous Function Call**.
4. Click **Edit Functions** on the right.
5. In **Function Management**, enable:
   - **Home Assistant device status query**
   - **Home Assistant device status modification**
6. Configure the selected functions with:
   - The Home Assistant address
   - The long-lived access token
   - The device-list string created above
7. Save the function configuration and agent configuration.
8. Restart or reinitialize the device, then test it.

Example voice command:

```text
Turn on the XXX light
```

## Method 2: Use Home Assistant as an LLM tool

### Behavior

This method transfers intent recognition to Home Assistant rather than handling function calls in the open-source environment. It uses Home Assistant's original operations and Xiaozhi's conversational ability.

To use open-source function-calling plugins and select from multiple supported LLM providers, use [Method 3](#method-3-use-the-home-assistant-mcp-service-recommended).

### Configuration

#### 1. Configure a Home Assistant voice assistant

Create or configure a voice assistant or a large-model tool in Home Assistant.

#### 2. Obtain the conversation agent ID

1. Open Home Assistant.
2. Click **Developer Tools**.
3. Open **Actions**.
4. Find or enter `conversation.process` and select **Conversation: Process**.

![image-20250504043539343](images/image-ha-integration-02.png)

5. In **Agent**, select the voice assistant configured in step 1.

![image-20250504043854760](images/image-ha-integration-03.png)

6. Switch to **YAML mode** in the lower-left corner.

![image-20250504043951126](images/image-ha-integration-04.png)

7. Copy the `agent_id` value, for example:

```text
01JP2DYMBDF7F4ZA2DMCF2AGX2
```

#### 3. Configure xiaozhi-esp32-server

Edit `xiaozhi-esp32-server/data/.config.yaml`:

1. Under the `LLM` configuration, find `Home Assistant`.
2. Set the Home Assistant address, API key, and `agent_id`.
3. Set `selected_module.LLM` to `HomeAssistant`.
4. Set `selected_module.Intent` to `nointent`.
5. Restart `xiaozhi-esp32-server`.

## Method 3: Use the Home Assistant MCP service (recommended)

### Behavior

Before using this method, install the [Model Context Protocol Server](https://www.home-assistant.io/integrations/mcp_server/) integration in Home Assistant.

This method enables xiaozhi-esp32-server plugins and allows the open-source service to use any LLM that supports function calling.

### Configuration

#### 1. Install the Home Assistant MCP service integration

Visit [Model Context Protocol Server](https://www.home-assistant.io/integrations/mcp_server/) for the official integration instructions.

To add it manually:

1. Open **Settings** → **Devices & Services**.
2. Click **Add Integration**.
3. Search for **Model Context Protocol Server**.
4. Complete the setup using the prompts.

#### 2. Configure the MCP server settings

Open `xiaozhi-server/data/.mcp_server_settings.json`.

If this file does not exist:

- Copy `xiaozhi-server/mcp_server_settings.json` to `xiaozhi-server/data/.mcp_server_settings.json`.
- Or [download the example file](https://github.com/xinnan-tech/xiaozhi-esp32-server/blob/main/main/xiaozhi-server/mcp_server_settings.json), save it in `data`, and rename it `.mcp_server_settings.json`.

Update the `mcpServers` entry:

```json
"Home Assistant": {
  "command": "mcp-proxy",
  "args": [
    "http://YOUR_HA_HOST/mcp_server/sse"
  ],
  "env": {
    "API_ACCESS_TOKEN": "YOUR_API_ACCESS_TOKEN"
  }
}
```

Replace `YOUR_HA_HOST` with the Home Assistant host. If your address includes a scheme, enter only the host and optional port. For example:

```text
192.168.1.101:8123
```

Replace `YOUR_API_ACCESS_TOKEN` with the long-lived access token created earlier.

If this is the only server in `mcpServers`, remove the trailing comma after the last entry. Otherwise, JSON parsing will fail.

Complete example:

```json
{
  "mcpServers": {
    "Home Assistant": {
      "command": "mcp-proxy",
      "args": [
        "http://192.168.1.101:8123/mcp_server/sse"
      ],
      "env": {
        "API_ACCESS_TOKEN": "abcd.efghi.jkl"
      }
    }
  }
}
```

#### 3. Configure the Xiaozhi LLM and intent modules

1. Select an LLM that supports `function_call`, such as ChatGLM or Doubao. Doubao example:
   - `model_name: doubao-1-5-pro-32k-250115`
2. In `xiaozhi-esp32-server/data/.config.yaml`, set the LLM configuration.
3. Set `selected_module.Intent` to `function_call`.
4. Restart `xiaozhi-esp32-server`.
