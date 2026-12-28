-- AddIndexTTS-vLLMStreaming TTSProviders
delete from `ai_model_provider` where id = 'SYSTEM_TTS_IndexStreamTTS';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_TTS_IndexStreamTTS', 'TTS', 'index_stream', 'IndexTTS-vLLMStreaming Synth', '[{"key":"api_url","label":"APIService Address","type":"string"},{"key":"voice","label":"Default voice","type":"string"},{"key":"audio_format","label":"Audio format","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"}]', 16, 1, NOW(), 1, NOW());

-- AddIndexTTS-vLLMStreaming TTSModel Configuration
delete from `ai_model_config` where id = 'TTS_IndexStreamTTS';
INSERT INTO `ai_model_config` VALUES ('TTS_IndexStreamTTS', 'TTS', 'IndexStreamTTS', 'IndexTTS-vLLMStreaming Synth', 0, 1, '{\"type\": \"index_stream\", \"api_url\": \"http://127.0.0.1:11996/tts\", \"voice\": \"jay_klee\", \"audio_format\": \"pcm\", \"output_dir\": \"tmp/\"}', NULL, NULL, 19, NULL, NULL, NULL, NULL);

-- UpdateIndexTTS-vLLMStreaming TTSconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/Ksuriuri/index-tts-vllm',
`remark` = 'IndexTTS-vLLMStreaming TTSconfiguration description：
1. IndexTTS-vLLMBased onIndex-TTSProjectsvLLMLogic Services，Provide fluid voice synthesis
2. Support multiple sound，Audio Nature，Fits to a variety of speech interactions.
3. We need to deploy first.IndexTTS-vLLMServices，Then configureAPIAddress
4. Support real-time current synthesis，With lower delay
5. Support custom sound，It's on the project.assetsRegister a new sound under folder
Deployment steps：
1. Cloning project：git clone https://github.com/Ksuriuri/index-tts-vllm.git
2. Installation Dependence：pip install -r requirements.txt
3. Start service：python app.py
4. Service Default Run In http://127.0.0.1:11996
5. If you need any other sound，To Projectassetsemotions
6. Support multiple audio formats：pcm、wav、mp3Wait.
If you need to know more about the configuration，Please.：https://github.com/Ksuriuri/index-tts-vllm/blob/master/README.md
' WHERE `id` = 'TTS_IndexStreamTTS';

-- AddIndexTTS-vLLMStreaming TTSSound
delete from `ai_tts_voice` where tts_model_id = 'TTS_IndexStreamTTS';
-- Default Sound
INSERT INTO `ai_tts_voice` VALUES ('TTS_IndexStreamTTS_0001', 'TTS_IndexStreamTTS', 'Jay Klee', 'jay_klee', 'Chinese及中English混合', NULL, NULL, NULL, NULL, 1, NULL, NULL, NULL, NULL);
