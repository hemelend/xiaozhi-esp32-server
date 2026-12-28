-- Modify CustomTTSInterface request definition
update `ai_model_provider` set `fields` =
'[{"key":"url","label":"Service Address","type":"string"},{"key":"method","label":"HTTP method","type":"string"},{"key":"params","label":"Request parameters","type":"dict","dict_name":"params"},{"key":"headers","label":"Request headers","type":"dict","dict_name":"headers"},{"key":"format","label":"Audio format","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"}]'
where `id` = 'SYSTEM_TTS_custom';

-- Modify CustomTTSconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = NULL,
`remark` = 'CustomTTSconfiguration description：
1. CustomTTSInterface services，Request parameters can be customised，There's plenty of access.TTSServices
2. Locally deployedKokoroTTSExample
3. If onlycpuRun：docker run -p 8880:8880 ghcr.io/remsky/kokoro-fastapi-cpu:latest
4. If onlygpuRun：docker run --gpus all -p 8880:8880 ghcr.io/remsky/kokoro-fastapi-gpu:latest
configuration description：
1. Yes.paramsMedium Configure Request Parameters,UseJSONFormat
   For example:KokoroTTS：{ "input": "{prompt_text}", "speed": 1, "voice": "zm_yunxi", "stream": true, "download_format": "mp3", "response_format": "mp3", "return_download_link": true }
2. Yes.headersCenter Configure Request Header
3. Setback Audio Format' WHERE `id` = 'TTS_CustomTTS';
