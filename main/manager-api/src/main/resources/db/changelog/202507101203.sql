-- OpenAI ASRModel provider
delete from `ai_model_provider` where id = 'SYSTEM_ASR_OpenaiASR';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_OpenaiASR', 'ASR', 'openai', 'OpenAISpeech recognition', '[{"key": "base_url", "type": "string", "label": "Base URL"}, {"key": "model_name", "type": "string", "label": "Model name"}, {"key": "api_key", "type": "string", "label": "API key"}, {"key": "output_dir", "type": "string", "label": "Output directory"}]', 9, 1, NOW(), 1, NOW());


-- OpenAI ASRModel Configuration
delete from `ai_model_config` where id = 'ASR_OpenaiASR';
INSERT INTO `ai_model_config` VALUES ('ASR_OpenaiASR', 'ASR', 'OpenaiASR', 'OpenAISpeech recognition', 0, 1, '{\"type\": \"openai\", \"api_key\": \"\", \"base_url\": \"https://api.openai.com/v1/audio/transcriptions\", \"model_name\": \"gpt-4o-mini-transcribe\", \"output_dir\": \"tmp/\"}', NULL, NULL, 9, NULL, NULL, NULL, NULL);

-- groq ASRModel Configuration
delete from `ai_model_config` where id = 'ASR_GroqASR';
INSERT INTO `ai_model_config` VALUES ('ASR_GroqASR', 'ASR', 'GroqASR', 'GroqSpeech recognition', 0, 1, '{\"type\": \"openai\", \"api_key\": \"\", \"base_url\": \"https://api.groq.com/openai/v1/audio/transcriptions\", \"model_name\": \"whisper-large-v3-turbo\", \"output_dir\": \"tmp/\"}', NULL, NULL, 10, NULL, NULL, NULL, NULL);


-- UpdateOpenAI ASRconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://platform.openai.com/docs/api-reference/audio/createTranscription',
`remark` = 'OpenAI ASRconfiguration description：
1. Yes.OpenAIOpen Platform Create emotions and Accessapi_key
2. Supporting、English、Day、Multiple voice recognition in Korea，Specific reference documentshttps://platform.openai.com/docs/guides/speech-to-text
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
**OpenAi ASRApplication steps：**
1.LoginOpenAI Platform。https://auth.openai.com/log-in
2.Createapi-key  https://platform.openai.com/settings/organization/api-keys
3.Models can be selectedgpt-4o-transcribeorGPT-4o mini Transcribe
' WHERE `id` = 'ASR_OpenaiASR';

-- UpdateGroq ASRconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.groq.com/docs/speech-to-text',
`remark` = 'Groq ASRconfiguration description：
1.Logingroq Console。https://console.groq.com/home
2.Createapi-key  https://console.groq.com/keys
3.Models can be selectedwhisper-large-v3-turboorwhisper-large-v3（distil-whisper-large-v3-enSupport for English only）
' WHERE `id` = 'ASR_GroqASR';
