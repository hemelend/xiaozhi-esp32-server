# Weather Plugin Guide

## Overview

The `get_weather` plugin is a core weather feature of the Xiaozhi ESP32 voice assistant. It provides current weather and a seven-day forecast for locations across China through the QWeather API.

## Obtain an API key

### 1. Register a QWeather account

1. Visit the [QWeather console](https://console.qweather.com/).
2. Register an account and verify your email address.
3. Sign in to the console.

### 2. Create a project and obtain an API key

1. In the console, open [Project Management](https://console.qweather.com/project?lang=zh) and create a project.
2. Enter the project name, for example, “Xiaozhi Voice Assistant.”
3. Save the project.
4. Open the new project and create a credential.
5. Enter the credential details:
   - **Credential name:** For example, “Xiaozhi Voice Assistant”
   - **Authentication method:** Select **API Key**
6. Save the credential.
7. Copy the credential's `API Key`. This is the first required value.

### 3. Obtain the API host

1. Open [Settings](https://console.qweather.com/setting?lang=zh) → **API Host**.
2. Copy the dedicated `API Host` address assigned to your account. This is the second required value.

You now have both required values: `API Key` and `API Host`.

## Configuration

Choose one of the following methods.

### Option 1: Use the control panel (recommended)

1. Sign in to the control panel.
2. Open the role configuration page.
3. Select the agent to configure.
4. Click **Edit Functions**.
5. In the parameter configuration area on the right, find the weather plugin.
6. Enable the plugin.
7. Copy the `API Key` into the **Weather Plugin API Key** field.
8. Copy the `API Host` into the **Developer API Host** field.
9. Save the configuration and save the agent configuration.

### Option 2: Use a single-module xiaozhi-server deployment

Edit `data/.config.yaml`:

1. Copy the `API Key` into `api_key`.
2. Copy the `API Host` into `api_host`.
3. Enter the default city in `default_location`, for example, `Guangzhou`.

```yaml
plugins:
  get_weather:
    api_key: "your-heweather-api-key"
    api_host: "your-heweather-api-host"
    default_location: "your-default-city"
```

