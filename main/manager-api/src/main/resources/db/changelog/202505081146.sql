-- Add BaiduASRModel Configuration
delete from `ai_model_config` where `id` = 'ASR_BaiduASR';
INSERT INTO `ai_model_config` VALUES ('ASR_BaiduASR', 'ASR', 'BaiduASR', 'BaiduSpeech recognition', 0, 1, '{\"type\": \"baidu\", \"app_id\": \"\", \"api_key\": \"\", \"secret_key\": \"\", \"dev_pid\": 1537, \"output_dir\": \"tmp/\"}', NULL, NULL, 7, NULL, NULL, NULL, NULL);


-- Add BaiduASRProviders
delete from `ai_model_provider` where `id` = 'SYSTEM_ASR_BaiduASR';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_BaiduASR', 'ASR', 'baidu', 'BaiduSpeech recognition', '[{"key":"app_id","label":"Application App ID","type":"string"},{"key":"api_key","label":"API key","type":"string"},{"key":"secret_key","label":"Secret key","type":"string"},{"key":"dev_pid","label":"Language parameter","type":"number"},{"key":"output_dir","label":"Output directory","type":"string"}]', 7, 1, NOW(), 1, NOW());


-- Update 100 degreesASRconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.bce.baidu.com/ai-engine/old/#/ai/speech/app/list',
`remark` = '100 degreesASRconfiguration description：
1. Visits https://console.bce.baidu.com/ai-engine/old/#/ai/speech/app/list
2. Create a new application
3. AccessAppID、API keyandSecret key
4. Fill in configuration file
View resource level：https://console.bce.baidu.com/ai-engine/old/#/ai/speech/overview/resource/list
Description of language parameters：https://ai.baidu.com/ai-doc/SPEECH/0lbxfnc9b
' WHERE `id` = 'ASR_BaiduASR';

-- Update Doubao supply field
update `ai_model_provider` set `fields` =
'[{"key":"appid","label":"Application ID","type":"string"},{"key":"access_token","label":"Access token","type":"string"},{"key":"cluster","label":"Cluster","type":"string"},{"key":"boosting_table_name","label":"Hotword file","type":"string"},{"key":"correct_table_name","label":"Replacement wordFile name","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"}]'
where `id` = 'SYSTEM_ASR_DoubaoASR';

-- Update DoubaoASRconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/speech/app',
`remark` = 'Doubao ASRconfiguration description：
1. Need to create applications and access the volcano engine consoleappidandaccess_token
2. Chinese Voice Recognition Support
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://console.volcengine.com/speech/app
2. Create a new application
3. Accessappidandaccess_token
4. Fill in configuration file
If you need to set the word，Please.：https://www.volcengine.com/docs/6561/155738
' WHERE `id` = 'ASR_DoubaoASR';
