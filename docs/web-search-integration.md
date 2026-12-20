# Web Search Plugin Guide

## Overview

The `web_search` plugin supports real-time web searches during conversations and returns search results in the dialogue. It supports five providers: Metaso, Tavily, Serply, Outcrawl, and SpecStream.

## Obtain an API key

The plugin supports the following providers:

- **Tavily Search:** 1,000 requests per month.
- **Metaso Search:** Provides higher-quality domestic data sources.
- **Serply Search:** Returns Google search results, with 2,500 free requests after registration and a paid plan afterward.
- **Outcrawl Search:** An AI-focused web search API, with 1,000 free credits per month.
- **SpecStream Search:** Includes $10 in free credit after registration. Each result includes source links and summaries with publication dates. Search costs $5 per 1,000 requests, with a maximum of 10 results per request.

### Metaso

- Open [Metaso Search API](https://metaso.cn/search-api/api-keys), register, and sign in.
- Open **API Key Management** and click **Create new Key**.
- Copy the key. Metaso keys use the `mk-` prefix.

### Tavily

- Open the [Tavily console](https://app.tavily.com/home), register, and sign in.
- Create an API key.
- Copy the key. Tavily keys use the `tvly-` prefix.

### Serply

- Open [Serply](https://serply.io), register, and sign in.
- Create an API key in the console.
- Copy the key.
- See the [Serply documentation](https://serply.io/docs).

### Outcrawl

- Open [Outcrawl](https://outcrawl.ai), register, and sign in.
- Create an API key in the console.
- Copy the key.
- See the [Outcrawl documentation](https://outcrawl.ai/docs/search/overview).

### SpecStream

- Open [SpecStream](https://specstream.ai/signup?src=xiaozhi-esp32-server), register, and sign in.
- Open **Agents & API** in the workspace and create an API key.
- Copy the key.
- See the [SpecStream documentation](https://specstream.ai/search-api).

## Configuration

Choose one of the following methods.

### Full-module deployment using the control panel (recommended)

1. Sign in to the control panel.
2. Open **Configure Roles**, then select the agent.
3. Click **Edit Functions**.
4. In the right parameter panel, find **Web Search**.
5. Enable **Web Search**.
6. Set the search provider to `metaso`, `tavily`, `serply`, `outcrawl`, or `specstream`, and enter the matching API key.
7. Save the function and agent configuration.

### Single-module xiaozhi-server deployment

Edit `data/.config.yaml`:

- Set `provider` to `metaso`, `tavily`, `serply`, `outcrawl`, or `specstream`.
- Set `api_key` to the API key obtained above.

```yaml
plugins:
  web_search:
    provider: "metaso"
    api_key: "<your-api-key>"
```

To customize the number of results or tool description, add `max_results` and `description`:

```yaml
plugins:
  web_search:
    provider: "metaso"
    description: "Search the web when the user explicitly asks for information that requires an online search."
    max_results: 5
    api_key: "<your-api-key>"
```

Ensure `web_search` is enabled in the `functions` list:

```yaml
plugins:
  functions:
    - web_search
```

Restart the service after updating the configuration.
