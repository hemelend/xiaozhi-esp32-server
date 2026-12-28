-- PaddleSpeechTTS：The IQ protocol is closed. websocket（with xiaozhi-server Achieving coherence）

UPDATE `ai_model_provider`
SET `fields` = JSON_ARRAY(
    JSON_OBJECT('key', 'protocol', 'label', 'AgreementsType', 'type', 'string', 'options', JSON_ARRAY('websocket')),
    JSON_OBJECT('key', 'url', 'label', 'Service Address', 'type', 'string'),
    JSON_OBJECT('key', 'spk_id', 'label', 'Voice', 'type', 'int'),
    JSON_OBJECT('key', 'sample_rate', 'label', 'Sample rate', 'type', 'float'),
    JSON_OBJECT('key', 'speed', 'label', 'Speed', 'type', 'float'),
    JSON_OBJECT('key', 'volume', 'label', 'Volume', 'type', 'float'),
    JSON_OBJECT('key', 'save_path', 'label', 'SavePath', 'type', 'string')
)
WHERE `id` = 'SYSTEM_TTS_PaddleSpeechTTS';

UPDATE `ai_model_config`
SET `remark` = 'PaddleSpeechTTS configuration description：
1. PaddleSpeech It's a voice synthesis tool for the open source of the PaddleSpeech.，Support local offline deployment and model training。paddlepaddleA PaddlePaddle frame address：https://www.paddlepaddle.org.cn/
2. Current Only Support WebSocket Protocol for flow transfer（Reference Deployment Document：https://github.com/xinnan-tech/xiaozhi-esp32-server/blob/main/docs/paddlespeech-deploy.md）。
3. Local deployment before use paddlespeech Services，Service Default Run In ws://127.0.0.1:8092/paddlespeech/tts/streaming
4. Supports custom speakers、Speed、Volume and sampling rate。
'
WHERE `id` = 'TTS_PaddleSpeechTTS';
