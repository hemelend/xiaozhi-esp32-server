# Get Device Information Through MCP

This guide explains how to pass device information to an MCP tool through the system prompt.

## 1. Create a custom system prompt

Copy `agent-base-prompt.txt` from the `xiaozhi-server` directory into `data/` and rename it to `.agent-base-prompt.txt`.

## 2. Add the device ID to the context

Edit `data/.agent-base-prompt.txt`. Inside the `<context>` element, add:

```text
- **Device ID:** {{device_id}}
```

The `<context>` element can include the following runtime values:

```text
<context>
The following information is current. Use it directly; do not call a tool to retrieve it:
- **Device ID:** {{device_id}}
- **Current time:** {{current_time}}
- **Today's date:** {{today_date}} ({{today_weekday}})
- **Lunar date:** {{lunar_date}}
- **User's city:** {{local_address}}
- **Local weather for the next 7 days:** {{weather_info}}
</context>
```

## 3. Set the prompt template path

In `data/.config.yaml`, change:

```yaml
prompt_template: agent-base-prompt.txt
```

to:

```yaml
prompt_template: data/.agent-base-prompt.txt
```

## 4. Restart `xiaozhi-server`

## 5. Add the MCP parameter

Add a parameter named `device_id` with type `string` to your MCP tool, and describe it as the device ID.

## 6. Test the tool

Wake Xiaozhi and ask it to call the MCP tool. Verify that the tool receives the correct `device_id`.
