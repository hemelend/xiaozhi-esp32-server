-- Add paddle_speech Streaming TTS Providers
DELETE FROM `ai_model_provider` WHERE id = 'SYSTEM_TTS_PaddleSpeechTTS';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`)
VALUES ('SYSTEM_TTS_PaddleSpeechTTS', 'TTS', 'paddle_speech', 'PaddleSpeechTTS',
'[{"key":"protocol","label":"AgreementsType","type":"string","options":["websocket","http"]},{"key":"url","label":"Service Address","type":"string"},{"key":"spk_id","label":"Voice","type":"int"},{"key":"sample_rate","label":"Sample rate","type":"float"},{"key":"speed","label":"Speed","type":"float"},{"key":"volume","label":"Volume","type":"float"},{"key":"save_path","label":"SavePath","type":"string"}]',
17, 1, NOW(), 1, NOW());

-- Add paddle_speech Streaming TTS Model Configuration
DELETE FROM `ai_model_config` WHERE id = 'TTS_PaddleSpeechTTS';
INSERT INTO `ai_model_config` VALUES ('TTS_PaddleSpeechTTS', 'TTS', 'PaddleSpeechTTS', 'PaddleSpeechTTS', 0, 1,
'{"type": "paddle_speech", "protocol": "websocket", "url": "ws://127.0.0.1:8092/paddlespeech/tts/streaming", "spk_id": "0", "sample_rate": 24000, "speed": 1.0, "volume": 1.0, "save_path": "./streaming_tts.wav"}',
NULL, NULL, 20, NULL, NULL, NULL, NULL);

-- Update PaddleSpeechTTS configuration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/PaddlePaddle/PaddleSpeech',
`remark` = 'PaddleSpeechTTS configuration description：
1. PaddleSpeech It's a voice synthesis tool for the open source of the PaddleSpeech.，Support local offline deployment and model training。paddlepaddleA PaddlePaddle frame address：https://www.paddlepaddle.org.cn/
2. Support WebSocket and HTTP Agreements，Default Use WebSocket Perform flow transfer（Reference Deployment Document：https://github.com/xinnan-tech/xiaozhi-esp32-server/blob/main/docs/paddlespeech-deploy.md）。
3. Local deployment before use paddlespeech Services，Service Default Run In ws://127.0.0.1:8092/paddlespeech/tts/streaming
4. Supports custom speakers、Speed、Volume and sampling rate。
' WHERE `id` = 'TTS_PaddleSpeechTTS';

-- Remove old sound and add the default sound
DELETE FROM `ai_tts_voice` WHERE tts_model_id = 'TTS_PaddleSpeechTTS';
INSERT INTO `ai_tts_voice` VALUES ('TTS_PaddleSpeechTTS_0000', 'TTS_PaddleSpeechTTS', 'Default', '0', 'Chinese', NULL, NULL, NULL, NULL, 1, NULL, NULL, NULL, NULL);
