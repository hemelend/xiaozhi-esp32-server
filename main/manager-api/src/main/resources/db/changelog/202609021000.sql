-- Alibaba Bailian Streaming TTS Supporting operational space WebSocket Address

UPDATE `ai_model_provider`
SET `fields` = JSON_ARRAY(
    JSON_OBJECT('key', 'api_key', 'type', 'string', 'label', 'API key'),
    JSON_OBJECT(
        'key', 'ws_url',
        'type', 'string',
        'label', 'WebSocket URL（HamWorkspace ID）',
        'default', 'wss://dashscope.aliyuncs.com/api-ws/v1/inference/'
    ),
    JSON_OBJECT('key', 'output_dir', 'type', 'string', 'label', 'Output directory'),
    JSON_OBJECT('key', 'model', 'type', 'string', 'label', 'Model'),
    JSON_OBJECT('key', 'voice', 'type', 'string', 'label', 'Voice'),
    JSON_OBJECT('key', 'format', 'type', 'string', 'label', 'Audio format'),
    JSON_OBJECT('key', 'sample_rate', 'type', 'number', 'label', 'Sample rate'),
    JSON_OBJECT('key', 'volume', 'type', 'number', 'label', 'Volume'),
    JSON_OBJECT('key', 'rate', 'type', 'number', 'label', 'Speed'),
    JSON_OBJECT('key', 'pitch', 'type', 'number', 'label', 'Sound')
)
WHERE `id` = 'SYSTEM_TTS_AliBLStreamTTS';

UPDATE `ai_model_config`
SET `config_json` = JSON_SET(
    `config_json`,
    '$.ws_url',
    COALESCE(
        NULLIF(JSON_UNQUOTE(JSON_EXTRACT(`config_json`, '$.ws_url')), ''),
        'wss://dashscope.aliyuncs.com/api-ws/v1/inference/'
    )
)
WHERE `id` = 'TTS_AliBLStreamTTS';

UPDATE `ai_model_config`
SET `remark` = 'Alibaba Bailian Streaming TTS configuration description：
1. API keys for Current Space Available DashScope API key
2. Public Mode Available wss://dashscope.aliyuncs.com/api-ws/v1/inference/
3. China2（Beijing）Operational space completion wss://<WorkspaceId>.cn-beijing.maas.aliyuncs.com/api-ws/v1/inference
4. Singapore operational space fillout wss://<WorkspaceId>.ap-southeast-1.maas.aliyuncs.com/api-ws/v1/inference
5. Will <WorkspaceId> Replace with real operating space ID；Only Aliyun. WSS Reason Address
6. Support CosyVoice Streaming synthesis and volume、Speed、Sound Configuration'
WHERE `id` = 'TTS_AliBLStreamTTS';
