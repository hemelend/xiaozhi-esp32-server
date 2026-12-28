# Context Provider Integration Guide

## Overview

Context providers supply external data to the system prompt when Xiaozhi wakes up.

When Xiaozhi wakes up, the system requests data from configured external services and injects the results into the LLM's system prompt.

The features serve different purposes:
- **Context providers** give the assistant information about the current state of the world.
- **Memory** retains relevant information from previous conversations.
- **MCP and function calling** let the assistant invoke tools when it needs to perform an action or retrieve specific information.

Context providers can expose data such as:
- Health sensor readings, such as body temperature, blood pressure, and oxygen level
- Live operational data, such as server load, to-do items, and stock information
- Other information available through an HTTP API

> **Note:** Context providers supply information when Xiaozhi wakes up. To fetch data on demand during a conversation, combine them with MCP tools.

## Rationale

1. **Configure sources:** Add one or more HTTP API URLs.
2. **Request data:** When building the prompt, the system requests each configured API if the prompt template contains the `{{ dynamic_context }}` placeholder.
3. **Inject the results:** API responses are formatted as Markdown lists and inserted in place of `{{ dynamic_context }}`.

## Interface specification

Your API must meet the following requirements:

- **HTTP method:** `GET`
- **Request header:** The system automatically adds a `device-id` header.
- **Response format:** JSON containing `code` and `data` fields.

### Response Example

**Example 1: Return an object**
```json
{
  "code": 0,
  "msg": "success",
  "data": {
    "Living room temperature": "26 C",
    "Living room humidity": "45%",
    "Front door": "Closed"
  }
}
```
*Injected prompt content:*
```markdown
<context>
- **Living room temperature:** 26 C
- **Living room humidity:** 45%
- **Front door:** Closed
</context>
```

**Example 2: Return a list**
```json
{
  "code": 0,
  "data": [
    "You have 10 items on your to-do list.",
    "The car is currently traveling at 100 km/h."
  ]
}
```
*Injected prompt content:*
```markdown
<context>
- You have 10 items on your to-do list.
- The car is currently traveling at 100 km/h.
</context>
```

## Configuration

### Option 1: Configure in the Smart Console (full-module deployment)

1. Sign in to the Smart Console and open **Agent Configuration**.
2. Find the **Context Providers** setting and click **Edit Sources**.
3. Click **Add** and enter the API URL.
4. If the API requires authentication, add an `Authorization` or other header in **Request Headers**.
5. Save the configuration.

### Option 2: Configure in a file (single-module deployment)

Edit `xiaozhi-server/data/.config.yaml` and add a `context_providers` section:

```yaml
# Context provider configuration
context_providers:
  - url: "http://api.example.com/data"
    headers:
      Authorization: "Bearer your-token"
  - url: "http://another-api.com/data"
```

## Enable functionality

The default system prompt template (`data/.agent-base-prompt.txt`) already contains the `{{ dynamic_context }}` placeholder. You do not need to add it yourself.

**Example:**

```markdown
<context>
The following information is current. Use it directly; do not call a tool to retrieve it:
- **Device ID:** {{device_id}}
- **Current time:** {{current_time}}
...
{{ dynamic_context }}
</context>
```

> **Note:** To disable this feature, remove all context provider configurations or delete the `{{ dynamic_context }}` placeholder from the prompt template.

## Appendix: Mock API server for testing

Use this Python mock server to test the API locally during development.

**mock_api_server.py**

```python
import http.server
import socketserver
import json
from urllib.parse import urlparse, parse_qs

# Set the port number.
PORT = 8081

class MockRequestHandler(http.server.SimpleHTTPRequestHandler):
    def do_GET(self):
        # Parse the path and query parameters.
        parsed_path = urlparse(self.path)
        path = parsed_path.path
        query = parse_qs(parsed_path.query)

        response_data = {}
        status_code = 200

        print(f"Received request: {path}, parameters: {query}")

        # Case 1: Simulate health data (return a dictionary).
        # Endpoint: /health
        # Read device_id from the request header.
        if path == "/health":
            device_id = self.headers.get("device-id", "unknown_device")
            print(f"device_id: {device_id}")
            response_data = {
                "code": 0,
                "msg": "success",
                "data": {
                    "Test device ID": device_id,
                    "Heart rate": "80 bpm",
                    "Blood pressure": "120/80 mmHg",
                    "Status": "Good"
                }
            }

        # Case 2: Simulate a news list.
        # Endpoint: /news/list
        elif path == "/news/list":
            response_data = {
                "code": 0,
                "msg": "success",
                "data": [
                    "Top story: Python 3.14 released",
                    "Technology: AI assistants are changing daily life",
                    "Local news: Heavy rain is expected tomorrow; bring an umbrella"
                ]
            }

        # Case 3: Simulate a weather summary.
        # Endpoint: /weather/simple
        elif path == "/weather/simple":
            response_data = {
                "code": 0,
                "msg": "success",
                "data": "Sunny becoming cloudy today, with temperatures of 20-25 C. Air quality is good; it is a nice day to go out."
            }

        # Case 4: Simulate device details.
        # Endpoint: /device/info
        # Read device_id from the request header.
        elif path == "/device/info":
            device_id = self.headers.get("device-id", "unknown_device")
            response_data = {
                "code": 0,
                "msg": "success",
                "data": {
                    "Query method": "Request header",
                    "Device ID": device_id,
                    "Battery": "85%",
                    "Firmware": "v2.0.1"
                }
            }
        
        # Case 5: Return 404 for unknown endpoints.
        else:
            status_code = 404
            response_data = {"error": "Endpoint not found"}

        # Send the response.
        self.send_response(status_code)
        self.send_header('Content-type', 'application/json; charset=utf-8')
        self.end_headers()
        self.wfile.write(json.dumps(response_data, ensure_ascii=False).encode('utf-8'))

# Start the server.
# Allow address reuse to avoid errors during quick restarts.
socketserver.TCPServer.allow_reuse_address = True
with socketserver.TCPServer(("", PORT), MockRequestHandler) as httpd:
    print(f"==================================================")
    print(f"Mock API server started: http://localhost:{PORT}")
    print(f"Available endpoints:")
    print(f"1. [Object] http://localhost:{PORT}/health")
    print(f"2. [List] http://localhost:{PORT}/news/list")
    print(f"3. [Text] http://localhost:{PORT}/weather/simple")
    print(f"4. [Device info] http://localhost:{PORT}/device/info")
    print(f"==================================================")
    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        print("\nServer stopped")
```
