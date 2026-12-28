-- IncreaseLinkeraiTTSProviders and model configuration
delete from `ai_model_provider` where id = 'SYSTEM_TTS_LinkeraiTTS';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_TTS_LinkeraiTTS', 'TTS', 'linkerai', 'LinkeraiText-to-speech', '[{"key":"api_url","label":"APIAddress","type":"string"},{"key":"audio_format","label":"Audio format","type":"string"},{"key":"access_token","label":"Access token","type":"string"},{"key":"voice","label":"Default voice","type":"string"}]', 14, 1, NOW(), 1, NOW());

delete from `ai_model_config` where id = 'TTS_LinkeraiTTS';
INSERT INTO `ai_model_config` VALUES ('TTS_LinkeraiTTS', 'TTS', 'LinkeraiTTS', 'LinkeraiText-to-speech', 0, 1, '{\"type\": \"linkerai\", \"api_url\": \"https://tts.linkerai.cn/tts\", \"audio_format\": \"pcm\", \"access_token\": \"U4YdYXVfpwWnk2t5Gp822zWPCuORyeJL\", \"voice\": \"OUeAo1mhq6IBExi\"}', NULL, NULL, 17, NULL, NULL, NULL, NULL);

-- LinkeraiTTSModel Configuration Description Document
UPDATE `ai_model_config` SET
`doc_link` = 'https://tts.linkerai.cn/docs',
`remark` = 'LinkeraiProfile description for speech synthesis services：
1. Visits https://linkerai.cn Register and get access tokens
2. Defaultaccess_tokenFor testing，Do not use it for commercial purposes.
3. Support sound cloning functions，You can upload your own audio.，FillvoiceParameters
4. IfvoiceParameters are empty，Default sounds will be used' WHERE `id` = 'TTS_LinkeraiTTS';


delete from `ai_tts_voice` where tts_model_id = 'TTS_LinkeraiTTS';
INSERT INTO `ai_tts_voice` VALUES ('TTS_LinkeraiTTS_0001', 'TTS_LinkeraiTTS', '芷若', 'OUeAo1mhq6IBExi', 'Chinese', NULL, NULL, 1, NULL, NULL, NULL, NULL);
