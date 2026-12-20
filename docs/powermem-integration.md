# Integrate PowerMem Memory

## Introduction

[PowerMem](https://www.powermem.ai/) is an open-source agent memory component from OceanBase. It provides memory storage, summarization, and retrieval for AI agents.

PowerMem itself is free to use. Your costs depend on the LLM and database you choose:
- SQLite with a free LLM, such as `glm-4-flash`, can be used at no cost.
- Cloud LLMs and managed databases may incur provider fees.

> 💡 **Performance:** OceanBase is recommended for higher performance. Use SQLite when you need a lightweight setup.

- **GitHub**: https://github.com/oceanbase/powermem
- **Website**: https://www.powermem.ai/
- **Examples**: https://github.com/oceanbase/powermem/tree/main/examples

## Features

- **Local summarization:** Use an LLM to extract and summarize memories.
- **User profiles:** `UserMemory` extracts details such as names, occupations, and interests, and updates profiles over time.
- **Memory decay:** Automatically de-emphasizes outdated or less relevant information.
- **Multiple storage backends:** OceanBase, SeekDB, PostgreSQL, and SQLite.
- **Multiple LLM providers:** Supports Qwen, Zhipu, OpenAI, and other providers.
- **Semantic search:** Retrieve relevant memories using vector search.
- **Private deployment:** Supports locally hosted services and databases.

## Installation

PowerMem is included in the project dependencies. To install it manually:

```bash
pip install powermem
```

## Configuration

### Basic Configuration

Configure PowerMem in `config.yaml`:

```yaml
selected_module:
  Memory: powermem

Memory:
  powermem:
    type: powermem
    # Enable user profile support.
    # Supported stores: oceanbase, seekdb, sqlite (PowerMem 0.3.0+).
    enable_user_profile: true
    
    # ========== LLM configuration ==========
    llm:
      provider: openai  # Options include qwen, openai, and zhipu.
      config:
        api_key: <your-llm-api-key>
        model: qwen-plus
        # openai_base_url: https://api.openai.com/v1  # Optional custom service URL.
    
    # ========== Embedding configuration ==========
    embedder:
      provider: openai  # Options include qwen and openai.
      config:
        api_key: <your-embedding-api-key>
        model: text-embedding-v4
        openai_base_url: https://dashscope.aliyuncs.com/compatible-mode/v1
        # embedding_dims: 1024  # Set this when the vector dimension is not 1536.
    
    # ========== Database configuration ==========
    vector_store:
      provider: sqlite  # Options: oceanbase (recommended), seekdb (recommended), postgres, sqlite (lightweight).
      config: {}  # SQLite requires no additional configuration.
```

### Configuration parameters

#### LLM

| Parameter | Description | Options |
|------|------|--------|
| `llm.provider` | LLM provider | `qwen`, `openai`, `zhipu`, and others |
| `llm.config.api_key` | API Key | - |
| `llm.config.model` | Model name | Depends on the provider |
| `llm.config.openai_base_url` | Optional custom service URL | - |

#### Embeddings

| Parameter | Description | Options |
|------|------|--------|
| `embedder.provider` | Embedding provider | `qwen`, `openai`, and others |
| `embedder.config.api_key` | API Key | - |
| `embedder.config.model` | Model name | Depends on the provider |
| `embedder.config.openai_base_url` | Optional custom service URL | - |

#### Vector store

| Parameter | Description | Options |
|------|------|--------|
| `vector_store.provider` | Storage backend | `oceanbase` (recommended), `seekdb` (recommended), `postgres`, `sqlite` (lightweight) |
| `vector_store.config` | Database connection settings | Depends on the provider |

### Memory modes

PowerMem supports two memory modes:

| Mode | Configure | Functions | Storage Requirements |
|------|------|------|----------|
| **General memory** | `enable_user_profile: false` | Store and retrieve conversation memories | All supported databases |
| **User profiles** | `enable_user_profile: true` | Memory plus automatic user-profile extraction | OceanBase, SeekDB, SQLite |

> 📌 **Version note:** User profiles require PowerMem 0.3.0 or later and are supported with OceanBase, SeekDB, and SQLite.

### Configure Qwen (recommended)

1. Sign up at [Alibaba Cloud Bailian](https://bailian.console.aliyun.com/).
2. Create an API key in [API Key Management](https://bailian.console.aliyun.com/?apiKey=1#/api-key).
3. Configure PowerMem as follows:

```yaml
Memory:
  powermem:
    type: powermem
    enable_user_profile: true
    llm:
      provider: qwen
      config:
        api_key: sk-xxxxxxxxxxxxxxxx
        model: qwen-plus
    embedder:
      provider: openai
      config:
        api_key: sk-xxxxxxxxxxxxxxxx
        model: text-embedding-v4
        openai_base_url: https://dashscope.aliyuncs.com/compatible-mode/v1
    vector_store:
      provider: sqlite
      config: {}
```

### Free setup with Zhipu and SQLite

The `glm-4-flash` model and SQLite can provide a free setup:

1. Sign up at the [Zhipu AI open platform](https://bigmodel.cn/).
2. Create an API key on the [API Keys page](https://bigmodel.cn/usercenter/proj-mgmt/apikeys).
3. Configure PowerMem as follows:

```yaml
Memory:
  powermem:
    type: powermem
    enable_user_profile: true
    llm:
      provider: openai  # Use OpenAI-compatible mode.
      config:
        api_key: xxxxxxxxxxxxxxxx.xxxxxxxxxxxxxxxx
        model: glm-4-flash
        openai_base_url: https://open.bigmodel.cn/api/paas/v4/
    embedder:
      provider: openai
      config:
        api_key: xxxxxxxxxxxxxxxx.xxxxxxxxxxxxxxxx
        model: embedding-3
        openai_base_url: https://open.bigmodel.cn/api/paas/v4/
    vector_store:
      provider: sqlite
      config: {}
```

### Use OpenAI

```yaml
Memory:
  powermem:
    type: powermem
    enable_user_profile: true
    llm:
      provider: openai
      config:
        api_key: sk-xxxxxxxxxxxxxxxx
        model: gpt-4o-mini
        openai_base_url: https://api.openai.com/v1
    embedder:
      provider: openai
      config:
        api_key: sk-xxxxxxxxxxxxxxxx
        model: text-embedding-3-small
        openai_base_url: https://api.openai.com/v1
    vector_store:
      provider: sqlite
      config: {}
```

### Use OceanBase for higher performance

OceanBase is a suitable choice when you need higher database performance:

1. Deploy OceanBase locally or use its cloud service:
   - Open-source project: https://github.com/oceanbase/oceanbase
   - Cloud service: https://www.oceanbase.com/
2. Configure PowerMem as follows:

```yaml
Memory:
  powermem:
    type: powermem
    enable_user_profile: true
    llm:
      provider: qwen
      config:
        api_key: sk-xxxxxxxxxxxxxxxx
        model: qwen-plus
    embedder:
      provider: openai
      config:
        api_key: sk-xxxxxxxxxxxxxxxx
        model: text-embedding-v4
        openai_base_url: https://dashscope.aliyuncs.com/compatible-mode/v1
    vector_store:
      provider: oceanbase
      config:
        host: 127.0.0.1
        port: 2881
        user: root@test
        password: your_password
        db_name: powermem
        collection_name: memories  # Default value.
        embedding_model_dims: 1536  # Required embedding dimension.
```

## Per-device memory isolation

PowerMem uses the device ID (`device_id`) as the `user_id` to isolate memories:

- Each device has an independent memory space.
- Memories are not shared across devices.
- Conversations on the same device can reuse its stored memories.

## User profiles (`UserMemory`)

PowerMem provides the `UserMemory` class to extract user profile information from conversations.

> 📌 **Version note:** User profiles require PowerMem 0.3.0 or later and are supported with OceanBase, SeekDB, and SQLite.

### Enable user profiles

Set `enable_user_profile: true`:

```yaml
Memory:
  powermem:
    type: powermem
    enable_user_profile: true  # Enable user profiles.
    llm:
      provider: qwen
      config:
        api_key: sk-xxxxxxxxxxxxxxxx
        model: qwen-plus
    embedder:
      provider: openai
      config:
        api_key: sk-xxxxxxxxxxxxxxxx
        model: text-embedding-v4
        openai_base_url: https://dashscope.aliyuncs.com/compatible-mode/v1
    vector_store:
      provider: sqlite  # User profiles support oceanbase, seekdb, and sqlite.
      config: {}
```

### User profile features

| Feature | Description |
|------|------|
| **Profile extraction** | Extract details such as names, age, occupation, and interests from conversations. |
| **Continuous updates** | Refine the profile as the conversation continues. |
| **Profile-aware retrieval** | Use profile information with memory search to improve relevance. |
| **Memory decay** | De-emphasize outdated information over time. |

### How retrieval works

When user profiles are enabled, memory retrieval returns:
1. **User profile:** Basic information and interests.
2. **Relevant memories:** Past conversation details related to the current conversation.

> ✅ User profiles require PowerMem 0.3.0 or later and an OceanBase, SeekDB, or SQLite vector store.

## Comparison with other memory components

| Feature | PowerMem | mem0ai | mem_local_short |
|------|----------|--------|-----------------|
| Operation | Local summarization | Cloud API | Local summarization |
| Storage | Local or cloud database | Cloud | Local YAML file |
| Cost | Depends on the LLM and database | Free monthly quota: 1,000 requests | Free |
| Semantic search | ✅ Vector search | ✅ Vector search | ❌ Returns all memories |
| User profiles | ✅ `UserMemory` | ❌ | ❌ |
| Memory decay | ✅ | ❌ | ❌ |
| Private deployment | ✅ | ❌ Cloud only | ✅ |
| Storage backends | OceanBase, SeekDB, PostgreSQL, SQLite | — | YAML file |

## Common problems

### 1. API key error

If you see an `API key is required` error:
- Check that the LLM and embedding API keys are configured correctly.
- Verify that the keys are valid.

### 2. Model not found

If a model cannot be found:
- Verify the configured LLM and embedding model names.
- Confirm that the corresponding model service is available.

### 3. Connection timed out

If a connection times out:
- Check your network connection.
- If you use a proxy, configure `llm_base_url` and `embedding_base_url`.

## Verify the installation

Use these commands in the project's virtual environment to verify that PowerMem can be imported:

```bash
# Activate the virtual environment.
source .venv/bin/activate

# Test importing PowerMem.
python -c "from powermem import AsyncMemory; print('PowerMem import succeeded')"

# Test importing UserMemory (user profile support).
python -c "from powermem import UserMemory; print('UserMemory import succeeded')"
```

## Additional resources

- [PowerMem documentation](https://www.powermem.ai/)
- [PowerMem on GitHub](https://github.com/oceanbase/powermem)
- [PowerMem examples](https://github.com/oceanbase/powermem/tree/main/examples)
- [OceanBase website](https://www.oceanbase.com/)
- [OceanBase GitHub](https://github.com/oceanbase/oceanbase)
- [SeekDB GitHub](https://github.com/oceanbase/seekdb) (AI-native search database)
- [Alibaba Cloud Bailian](https://bailian.console.aliyun.com/)

