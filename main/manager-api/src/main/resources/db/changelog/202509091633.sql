-- Add general questionQwen3-ASR-FlashSpeech Recognition Service Configuration
delete from `ai_model_provider` where id = 'SYSTEM_ASR_Qwen3Flash';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_Qwen3Flash', 'ASR', 'qwen3_asr_flash', 'Qwen3-ASR-FlashSpeech recognition', '[{"key":"api_key","label":"API key","type":"password"},{"key":"base_url","label":"Service Address","type":"string"},{"key":"model_name","label":"Model name","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"}]', 17, 1, NOW(), 1, NOW());

delete from `ai_model_config` where id = 'ASR_Qwen3Flash';
INSERT INTO `ai_model_config` VALUES ('ASR_Qwen3Flash', 'ASR', 'Qwen3-ASR-Flash', 'I'm talking about voice recognition.Service', 0, 1, '{"type": "qwen3_asr_flash", "api_key": "", "base_url": "https://dashscope.aliyuncs.com/compatible-mode/v1", "model_name": "qwen3-asr-flash", "output_dir": "tmp/", "enable_lid": true, "enable_itn": true}', 'https://help.aliyun.com/zh/bailian/', 'Support manyLanguageIdentification、Sing recognition.、Noise Discovery', 20, NULL, NULL, NULL, NULL);

-- UpdateQwen3-ASR-FlashDescription document for model configuration
UPDATE `ai_model_config` SET
`doc_link` = 'https://bailian.console.aliyun.com/?apiKey=1&tab=doc#/doc/?type=model&url=2979031',
`remark` = 'DashScopeQwen3-ASR-Flashconfiguration description：
1. Getting on the Alibaba Cloud platform.https://bailian.console.aliyun.com/
2. CreateAPI-KEY  https://bailian.console.aliyun.com/#/api-key
3.Qwen3-ASR-FlashIt's a multi-modular base, based on a general question.，Support for multilingual recognition、Sing recognition.、Noise denial, etc.
' WHERE `id` = 'ASR_Qwen3Flash';
