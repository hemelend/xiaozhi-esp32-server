# Configure OTA Updates for a Single-Module Deployment

This guide explains how to enable automatic firmware updates for a single-module `xiaozhi-server` deployment. Full-module deployments can manage firmware through the Smart Console and do not need this configuration.

## Prerequisites

- A working single-module deployment of `xiaozhi-server`
- A device that can connect to the server

## 1. Prepare the firmware file

Create the firmware directory if it does not exist:

```bash
mkdir -p data/bin
```

Name each firmware file using this format:

```text
<DEVICE_MODEL>_<VERSION>.bin
```

The device model must match the model reported by the device. The version must begin with a number and may contain numbers, letters, periods, underscores, or hyphens. Examples:

```text
bread-compact-wifi_1.6.6.bin
lichuang-dev_2.0.0.bin
```

Copy the application firmware file into `data/bin/`:

```bash
cp xiaozhi.bin data/bin/<DEVICE_MODEL>_<VERSION>.bin
```

> **Important:** Use the application firmware file `xiaozhi.bin`, not the complete `merged-binary.bin` image.

## 2. Configure a public download address (public deployments only)

Skip this step for a local network deployment.

When generating a firmware download URL, the server uses the host and port configured by `server.vision_explain` as its public base address. If the device cannot reach the configured address, it will not be able to download firmware.

In `data/.config.yaml`, set `server.vision_explain` to an address reachable by the device:

```yaml
server:
  vision_explain: http://<PUBLIC_HOST>:8003/mcp/vision/explain
```

For example:

```yaml
server:
  vision_explain: http://yourdomain.com:8003/mcp/vision/explain
```

Do not use a container-only address such as `127.0.0.1` or `localhost`. If you use Nginx as a reverse proxy, configure the external host and port that the device can access.

## Troubleshooting

### The device does not receive a firmware update

- Verify that the file is in `data/bin/` and follows the `<DEVICE_MODEL>_<VERSION>.bin` naming format.
- Check that the model name matches the device model.
- Make sure the firmware version is newer than the version on the device.
- Review the server logs to confirm that the OTA request was handled.

### The device cannot download the firmware

- Verify that `server.vision_explain` contains the correct host and port.
- Confirm that the device can reach that address and that the firewall allows the connection.
- For Docker deployments, do not use a container-local address.
- For Nginx deployments, use the public address and port exposed by the proxy.

### Check the current device version

The OTA request log shows the current firmware version. For example:

```text
[ota_handler] - Device AA:BB:CC:DD:EE:FF is already up to date: 1.6.6
```

### A newly added firmware file is not detected

The firmware list is cached for 30 seconds by default. Wait for the cache to expire, restart `xiaozhi-server`, or reduce the `firmware_cache_ttl` setting.
