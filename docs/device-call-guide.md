# Device-to-Device Calling Guide

## Overview

Device calling lets two configured devices establish a two-way voice/data connection. When device A calls device B, the flow is:

```
Device A → Permission check → MQTT gateway → Remote wake-up of device B → Connection established → Call connected
```

## Prerequisites
1. You need at least two devices. Both must use an `ESP32-S3`, which supports remote wake-up.
2. Two microphones are recommended. A single-microphone device may work for testing, but call quality may be poor.
3. Use the [full-module deployment](Deployment_all.md), which provides the Smart Console needed to manage device permissions and communication.
4. Deploy and configure the [MQTT gateway](mqtt-gateway-integration.md) using code from May 27, 2026 or later. If the gateway is already deployed, verify that it is running a version from that date or later.

## Configuration

### Step 1: Enable the address book

1. Make sure the Smart Console version is `0.9.4` or later.
2. Sign in to the Smart Console.
3. Open **System Feature Configuration**.
4. Select **Address Book** in the feature list.
5. Click **Save Configuration**.

### Step 2: Configure device calling permissions

1. Open **Address Book** in the Smart Console.
2. Select device A from the device list. You can search by MAC address or description.
3. In the details panel, set a name for device B, such as **"Living Room"**.
4. Select the **Call Permission** checkbox for device B.
5. Click **Save**.

**For calls in both directions, configure permissions on both devices:**

- On device A, select and authorize device B.
- On device B, select and authorize device A.

### Step 3: Add the calling tool to the agent

1. Open **Agent Management** in the Smart Console.
2. For the agent associated with the configured device, click **Edit Agent**.
3. In the details panel, click **Edit Functions**.
4. Select the **Device Call** tool.
5. Click **Save Configuration**.
6. Save the agent configuration and restart the device.

### Step 4: Add remote wake-up support to the firmware

1. Add the remote wake-up tool to the [xiaozhi-esp32](https://github.com/78/xiaozhi-esp32) firmware using the MCP-based implementation. Supported versions are 2.1.0–2.2.6 (as of May 29, 2026).
2. Add the remote wake-up function declaration to `application.h`:
    ```cpp
    void RemoteWakeup(const std::string& reason);
    ```
3. Add the remote wake-up function to `application.cc`:
    ```cpp
    void Application::RemoteWakeup(const std::string& reason){
        if (!protocol_) {
            return;
        }

        auto state = GetDeviceState();
        
        if (state == kDeviceStateIdle) {
            audio_service_.EncodeWakeWord();

            if (!protocol_->IsAudioChannelOpened()) {
                SetDeviceState(kDeviceStateConnecting);
                if (!protocol_->OpenAudioChannel()) {
                    audio_service_.EnableWakeWordDetection(true);
                    return;
                }
            }
            std::string wake_word = reason;
    #if CONFIG_USE_AFE_WAKE_WORD || CONFIG_USE_CUSTOM_WAKE_WORD
            // Encode and send the wake word data to the server
            while (auto packet = audio_service_.PopWakeWordPacket()) {
                protocol_->SendAudio(std::move(packet));
            }
            // Set the chat state to wake word detected
            protocol_->SendWakeWordDetected(wake_word);
            SetListeningMode(aec_mode_ == kAecOff ? kListeningModeAutoStop : kListeningModeRealtime);
    #else
            // Set flag to play popup sound after state changes to listening
            // (PlaySound here would be cleared by ResetDecoder in EnableVoiceProcessing)
            play_popup_on_listening_ = true;
            SetListeningMode(aec_mode_ == kAecOff ? kListeningModeAutoStop : kListeningModeRealtime);
    #endif
        } else if (state == kDeviceStateSpeaking) {
            AbortSpeaking(kAbortReasonWakeWordDetected);
            SetDeviceState(kDeviceStateIdle);
        } else if (state == kDeviceStateActivating) {
            SetDeviceState(kDeviceStateIdle);
        }
    }
    ```
4. Add the remote wake-up tool to `mcp_server.cc`:
    ```cpp
    AddUserOnlyTool("self.remote_wakeup", "Remote wakeup function with configurable parameters",
        PropertyList({
            Property("reason", kPropertyTypeString, "Wakeup reason"),
        }),
        [this](const PropertyList& properties) -> ReturnValue {
            std::string reason = properties["reason"].value<std::string>();
            ESP_LOGI(TAG, "Wakeup reason=%s", reason.c_str());
            auto& app = Application::GetInstance();
            app.RemoteWakeup(reason);
            return true;
    ```
5. Follow the [firmware build and flash guide](firmware-build.md) to build and flash the firmware.
6. Whether the device has one or two microphones, enable the AEC feature when building the firmware.

### Step 5: Configure the MQTT gateway

1. Deploy the [MQTT gateway](mqtt-gateway-integration.md).
2. Confirm that it is running code from May 27, 2026 or later.

## Call process description

With two devices ready and the calling tool enabled in the Smart Console, ask one device to **"Call [device name]"** and check whether the other device responds.

## Common problems

### Q: Device B does not respond to a call

- Check whether device B is online in the Smart Console.
- Confirm that device B's firmware includes the remote wake-up tool.
- Check the MQTT gateway connection.
- Verify that permissions are configured in both directions, if needed.

### Q: Why do I see "No call permission"?

- In the Smart Console, confirm that device A has permission to call device B.
- Make sure you saved the permission change.

### Q: How can I tell whether the address book is enabled?

- The **Address Book** entry should appear in the Smart Console's top menu.

### Q: I say a device name, but it is recognized as a similar-sounding name. What can I do?
- Check whether your ASR service supports the name.
- With `FunASRServer`, add the name to the hotword file in the container, then restart the container.
- With Volcano Engine, add the name to the hotword list in the Volcano Engine console. In the Smart Console, open **Model Configuration**, edit the speech-recognition model, select the Volcano Engine streaming provider, and enter the hotword file name in the call settings.
- The hotword file name must also be set for both the Volcano Engine streaming provider and its 2.0 variant.
- Reconnect the device to apply the updated configuration. Devices that are already connected do not automatically reload it.

