-- AddpowermemMemory model provider
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`)
VALUES ('SYSTEM_Memory_powermem', 'Memory', 'powermem', 'PowerMemMemory', '[
  {"key":"enable_user_profile","label":"EnableUserImage","type":"boolean"},
  {"key":"llm_provider","label":"LLMProvider","type":"string"},
  {"key":"llm_api_key","label":"LLM API key","type":"string"},
  {"key":"llm_model","label":"LLMModel","type":"string"},
  {"key":"openai_base_url","label":"OpenAIBase URL","type":"string"},
  {"key":"embedding_provider","label":"EmbeddingProvider","type":"string"},
  {"key":"embedding_api_key","label":"Embedding API key","type":"string"},
  {"key":"embedding_model","label":"EmbeddingModel","type":"string"},
  {"key":"embedding_openai_base_url","label":"Embedding OpenAIBase URL","type":"string"},
  {"key":"embedding_dims","label":"EmbeddingDimensions","type":"integer"},
  {"key":"vector_store","label":"Vector StorageConfiguration(JSON)","type":"dict"}
]', 4, 1, NOW(), 1, NOW());

-- AddPowerMemMemory Model Configuration
INSERT INTO `ai_model_config` VALUES (
  'Memory_powermem',
  'Memory',
  'powermem',
  'PowerMemMemory',
  0,
  1,
  '{\"type\": \"powermem\", \"enable_user_profile\": true, \"llm_provider\": \"openai\", \"llm_api_key\": \"Yours.LLM API key\", \"llm_model\": \"qwen-plus\", \"openai_base_url\": \"\", \"embedding_provider\": \"openai\", \"embedding_api_key\": \"Your embedding.ModelAPI key\", \"embedding_model\": \"text-embedding-v4\", \"embedding_openai_base_url\": \"https://api.openai.com/v1\", \"embedding_dims\": \"\", \"vector_store\": {\"provider\": \"sqlite\", \"config\": {}}}',
  NULL,
  NULL,
  4,
  NULL,
  NULL,
  NULL,
  NULL
);


-- PowerMemMemory Configuration Description
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/oceanbase/powermem',
`remark` = 'PowerMemYes.OceanBaseOpen SourceagentMemory Component，Through LocalLLMMemories
GitHub: https://github.com/oceanbase/powermem
Network of officials: https://www.powermem.ai/
Use Example: https://github.com/oceanbase/powermem/tree/main/examples

【Cost justification】
PowerMemFree of charge.，Actual costs depend on the selectionLLMand database：
- Usesqlite + Free.LLM(Likeglm-4-flash) = It's completely free.
- Use cloudLLMOr cloud database = Fees for counterpart services

【enable_user_profile】User image function
- false: Use common memory mode(AsyncMemory)
- true: Use user image mode(UserMemory)，Automatically extract user information
- User image function support: oceanbase、seekdb、sqlite (powermem 0.3.0+)

【llm】LLMConfigure - For memory summary and user image extraction
  provider: LLMProvider，Optional value：
    - qwen: DashScope (https://bailian.console.aliyun.com/?apiKey=1#/api-key)
    - openai: OpenAICompatible Interface
    - zhipu: Think.AI (https://bigmodel.cn/usercenter/proj-mgmt/apikeys) - Recommended for free useglm-4-flash
  config: LLMConfigure parameters
    - api_key: API key (Required)
    - model: Model Name，Like qwen-plus、glm-4-flash Wait.
    - openai_base_url: Custom Service Address (Optional)，Like https://api.openai.com/v1
  Example:：
    {"provider": "zhipu", "config": {"api_key": "your_key", "model": "glm-4-flash"}}
    {"provider": "qwen", "config": {"api_key": "your_key", "model": "qwen-plus"}}

【embedder】EmbeddingConfigure - Used to quantify memory content
  provider: Embedded Model Provider，Optional value：
    - qwen: DashScope
    - openai: OpenAICompatible Interface
  config: EmbeddingConfigure parameters
    - api_key: API key (Required)
    - model: Model Name，Like text-embedding-v4、text-embedding-3-small Wait.
    - openai_base_url: Custom Service Address (Optional)
    - embedding_dims: Vector Dimension (Optional)，Not1536Time to Configure
  Example:：
    {"provider": "openai", "config": {"api_key": "your_key", "model": "text-embedding-v4", "openai_base_url": "https://dashscope.aliyuncs.com/compatible-mode/v1"}}

【vector_store】Database Storage Configuration - To store memory to quantify
  provider: Database Type，Optional value：
    - sqlite: Lightweight local database (Recommended for Introduction，No additional configuration required)
    - oceanbase: OceanBaseDatabase (Recommended for use in production，Best Performance)
    - seekdb: SeekDB (Recommendations，AIApply storage as one)
    - postgres: PostgreSQLDatabase

  SQLiteConfigure (No additional configuration required):
    {"provider": "sqlite", "config": {}}

  OceanBaseConfigure Example:
    {"provider": "oceanbase", "config": {
      "host": "127.0.0.1",
      "port": 2881,
      "user": "root@test",
      "password": "your_password",
      "db_name": "powermem",
      "collection_name": "memories",
      "embedding_model_dims": 1024
    }}
  Attention.：
    - collection_name: Default Table Name，If you create a dimension error, delete this table or change name
    - embedding_model_dims: Embedded vector dimension，Needs andembedderModel dimensions match
      For example, in the brain.：embedding-2The dimensions are...1024，embedding-3The dimensions are...2048

【Recommended configuration】
1. Total free programme：
   - LLM: zhipu + glm-4-flash (Free.)
   - Embedder: DashScope text-embedding-v4
   - Database: sqlite

2. Productive Environment Programme：
   - LLM: qwen-plus or other business models
   - Embedder: text-embedding-v4
   - Database: oceanbase or seekdb
'
WHERE `id` = 'Memory_powermem';
