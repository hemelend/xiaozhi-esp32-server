-- Add Alibaba BailianParaformerReal-time voice recognition service configuration
delete from `ai_model_provider` where id = 'SYSTEM_ASR_AliyunBLStream';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_AliyunBLStream', 'ASR', 'aliyunbl_stream', 'Alibaba Bailian ParaformerReal-time voice recognition', '[{"key":"api_key","label":"API key","type":"password"},{"key":"model","label":"Model name","type":"string"},{"key":"format","label":"Audio format","type":"string"},{"key":"sample_rate","label":"Sample rate","type":"number"},{"key":"output_dir","label":"Output directory","type":"string"}]', 18, 1, NOW(), 1, NOW());

delete from `ai_model_config` where id = 'ASR_AliyunBLStream';
INSERT INTO `ai_model_config` VALUES ('ASR_AliyunBLStream', 'ASR', 'AliyunBLStream', 'Alibaba Bailian ParaformerReal-time voice recognition', 0, 1, '{"type": "aliyunbl_stream", "api_key": "", "model": "paraformer-realtime-v2", "format": "pcm", "sample_rate": 16000, "disfluency_removal_enabled": false, "semantic_punctuation_enabled": false, "max_sentence_silence": 200, "multi_threshold_mode_enabled": false, "punctuation_prediction_enabled": true, "inverse_text_normalization_enabled": true, "output_dir": "tmp/"}', 'https://help.aliyun.com/zh/model-studio/websocket-for-paraformer-real-time-service', 'Support manyLanguage、Hotword Custom、Semantic Breaks, Advanced Functions', 21, NULL, NULL, NULL, NULL);

-- Update Alibaba BailianParaformerDescription document for model configuration
UPDATE `ai_model_config` SET
`doc_link` = 'https://help.aliyun.com/zh/model-studio/websocket-for-paraformer-real-time-service',
`remark` = 'Alibaba Bailian ParaformerReal-time voice recognition profile description：
1. Getting on the Alibaba Cloud platform. https://bailian.console.aliyun.com/
2. CreateAPI-KEY https://bailian.console.aliyun.com/#/api-key
3. Support models：paraformer-realtime-v2(Recommendations)、paraformer-realtime-8k-v2、paraformer-realtime-v1、paraformer-realtime-8k-v1
4. Functional characteristics：
   - Multilingual Support(Chinese、English、Japanese、Korean、German、French、Russian)
   - Hotword Custom(vocabulary_idParameters)，Please refer to details.：https://help.aliyun.com/zh/model-studio/custom-hot-words?
   - Semantic Breaks/VADBreak(semantic_punctuation_enabledParameters)
   - Auto Punctuation、ITN、Filter words etc.
5. Parameter Description：
   - model: Model Name，Recommendationsparaformer-realtime-v2
   - sample_rate: Sample rate(Hz)，v2Supports arbitrary sampling rates，v1Support only16000，8kVersion only supports8000
   - semantic_punctuation_enabled: falseYesVADBreak(Low delay)，trueBreak for semantics(High accuracy)
   - max_sentence_silence: VADBreak silent time threshold(200-6000ms)
' WHERE `id` = 'ASR_AliyunBLStream';


-- Update DoubaoASRProviders，Increase Configuration
delete from `ai_model_provider` where id = 'SYSTEM_ASR_DoubaoStreamASR';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_DoubaoStreamASR', 'ASR', 'doubao_stream', 'VolcengineSpeech recognition(Streaming)', '[{"key":"appid","label":"Application ID","type":"string"},{"key":"access_token","label":"Access token","type":"string"},{"key":"cluster","label":"Cluster","type":"string"},{"key":"boosting_table_name","label":"Hotword file","type":"string"},{"key":"correct_table_name","label":"Replacement wordFile name","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"},{"key":"end_window_size","label":"End-of-speech window (ms)","type":"number"},{"key":"enable_multilingual","label":"Enable multilingual recognition","type":"boolean"},{"key":"language","label":"Specified language code","type":"string"}]', 3, 1, NOW(), 1, NOW());
UPDATE `ai_model_config` SET
`remark` = 'Doubao ASRconfiguration description：
1. Doubao ASRAnd bean buns.(Streaming)ASRThe difference is...：Doubao ASRIt's a charge.，Doubao (Streaming)ASRIt's on time.
2. Usually, it's cheaper to charge back.，But the bean bun.(Streaming)ASRLarge model technology used，Better.
3. Need to create applications and access the volcano engine consoleappidandaccess_token
4. Chinese Voice Recognition Support
5. Network connection required
6. Save Output File Intmp/Contents
Application steps：
1. Visits https://console.volcengine.com/speech/app
2. Create a new application
3. Accessappidandaccess_token
4. Fill in configuration file
If you need to set the word，Please.：https://www.volcengine.com/docs/6561/155738
If multilingual recognition mode is opened，Please setlanguageWhen the key is empty，The model supports Chinese English、Shanghaiese、Guannan，Sichuan!、Shuxi!、Pure recognition。For other languages, please consult：https://www.volcengine.com/docs/6561/1354869
' WHERE `id` = 'ASR_DoubaoStreamASR';

-- Update DoubaoASRModel Configuration，Increaseenable_multilingualDefault value
UPDATE `ai_model_config` SET
`config_json` = JSON_SET(
    `config_json`,
    '$.enable_multilingual', false,
    '$.language', 'zh-CN'
)
WHERE `id` = 'ASR_DoubaoStreamASR'
AND JSON_EXTRACT(`config_json`, '$.enable_multilingual') IS NULL
AND JSON_EXTRACT(`config_json`, '$.language') IS NULL;


-- UpdateHuoshan bidirectional-streaming TTS provider Configuration，Add Multi-emotional Sound Parameters
UPDATE `ai_model_provider`
SET `fields` = '[{"key": "ws_url", "type": "string", "label": "WebSocket URL"}, {"key": "appid", "type": "string", "label": "Application ID"}, {"key": "access_token", "type": "string", "label": "Access token"}, {"key": "resource_id", "type": "string", "label": "Resource ID"}, {"key": "speaker", "type": "string", "label": "Default voice"}, {"key": "enable_ws_reuse", "type": "boolean", "label": "Enable WebSocket reuse", "default": true}, {"key": "speech_rate", "type": "number", "label": "Speed(-50~100)"}, {"key": "loudness_rate", "type": "number", "label": "Volume(-50~100)"}, {"key": "pitch", "type": "number", "label": "Sound high(-12~12)"}, {"key": "emotion_scale", "type": "number", "label": "Emotional strength(1-5)"}, {"key": "emotion", "type": "string", "label": "Emotion.Type"}]'
WHERE `id` = 'SYSTEM_TTS_HSDSTTS';

-- Update Default
UPDATE `ai_model_config` SET
`config_json` = JSON_SET(
    `config_json`,
    '$.emotion', 'neutral',
    '$.emotion_scale', 4
)
WHERE `id` = 'TTS_HuoshanDoubleStreamTTS'
AND JSON_EXTRACT(`config_json`, '$.emotion') IS NULL
AND JSON_EXTRACT(`config_json`, '$.emotion_scale') IS NULL;

-- Add document links and notes
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/speech/service/10007',
`remark` = 'Description of volcanic engine speech synthesis service configuration：
1. Visits https://www.volcengine.com/ Register and open the volcanic engine account.
2. Visits https://console.volcengine.com/speech/service/10007 Open a big voice synthesis model.，Buy sound
3. Fetch at the bottom of the pageappidandaccess_token
5. ResourcesIDFixed as：volc.service_type.10029（Big model voice synthesis and mix）
6. Link reuse：OpenWebSocketConnection reuse，DefaulttrueReduce loss of links（Attention.：Free links when re-used while listening）
7. Speed：-50~100，If omitted，defaults to0，Valid range-50~100
8. Volume：-50~100，If omitted，defaults to0，Valid range-50~100
9. Sound high：-12~12，If omitted，defaults to0，Valid range-12~12
10. Multi-emotional Parameters（Current only partial tone supports setting emotions）：
   Related Audio List：https://www.volcengine.com/docs/6561/1257544
    - emotion_scale：Emotional strength，Optional value as：1~5，Default value is4
    - emotion：Emotion type，Optional value as：neutral、happy、sad、angry、fearful、disgusted、surprised
' WHERE `id` = 'TTS_HuoshanDoubleStreamTTS';
