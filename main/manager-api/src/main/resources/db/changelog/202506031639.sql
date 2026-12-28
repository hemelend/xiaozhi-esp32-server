-- VLLMModel provider
delete from `ai_model_provider` where id = 'SYSTEM_ASR_DoubaoStreamASR';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_DoubaoStreamASR', 'ASR', 'doubao_stream', 'VolcengineSpeech recognition(Streaming)', '[{"key":"appid","label":"Application ID","type":"string"},{"key":"access_token","label":"Access token","type":"string"},{"key":"cluster","label":"Cluster","type":"string"},{"key":"boosting_table_name","label":"Hotword file","type":"string"},{"key":"correct_table_name","label":"Replacement wordFile name","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"}]', 3, 1, NOW(), 1, NOW());


-- VLLMModel Configuration
delete from `ai_model_config` where id = 'ASR_DoubaoStreamASR';
INSERT INTO `ai_model_config` VALUES ('ASR_DoubaoStreamASR', 'ASR', 'DoubaoStreamASR', 'Doubao voice recognition.(Streaming)', 0, 1, '{\"type\": \"doubao_stream\", \"appid\": \"\", \"access_token\": \"\", \"cluster\": \"volcengine_input_common\", \"output_dir\": \"tmp/\"}', NULL, NULL, 3, NULL, NULL, NULL, NULL);


-- Update DoubaoASRconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/speech/app',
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
' WHERE `id` = 'ASR_DoubaoASR';

UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/speech/app',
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
' WHERE `id` = 'ASR_DoubaoStreamASR';
