# Configure a Custom Server in Xiaozhi Firmware

## Step 1: Confirm the firmware version
The factory firmware has been updated to [version 1.6.1 and later](https://github.com/78/xiaozhi-esp32/releases).

## Step 2: Prepare the OTA address
If you use a full-module deployment, you should already have an OTA address.

Open the OTA address in a browser. For example:
```
https://2662r3426b.vicp.fun/xiaozhi/ota/
```

If the page says “OTA interface is working, WebSocket connections: X,” continue to the next step.

If it says “The OTA interface is not working properly,” you may not have configured the WebSocket address in the control panel. To configure it:

- 1. Sign in to the control panel as a super administrator.
- 2. Click `Parameter Management` in the top menu.
- 3. Find `server.websocket` in the list and enter your WebSocket address. For example:

```
wss://2662r3426b.vicp.fun/xiaozhi/v1/
```

After configuring the address, refresh the OTA page in your browser and verify that it is working. If it is not, check that the WebSocket service is running and that the WebSocket address is configured correctly.

## Step 3: Enable network mode
Connect to the device in network mode, open **Advanced Options** at the top of the page, enter your server's `ota` address, and click **Save**. Restart the device.
![OTA address settings](../docs/images/firmware-setting-ota.png)

## Step 4: Wake the device and view the logs
Wake the device and check whether the logs show normal output.


## Common problems

[1. Why are Korean, Japanese, and English words also recognized?](./FAQ.md)

[2. Why does it show “TTS Job Error: File does not exist”?](./FAQ.md)

[3. Why does TTS always fail or time out?](./FAQ.md)

[4. My Wi-Fi network connects to a self-hosted server, but 4G mode does not match.](./FAQ.md)

[5. How can I reduce dialogue response latency?](./FAQ.md)

[6. Why does the device interrupt before I finish speaking?](./FAQ.md)

[7. How do I control lights, air conditioners, and remote switches with Xiaozhi?](./FAQ.md)
