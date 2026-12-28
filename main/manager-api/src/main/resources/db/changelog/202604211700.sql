-- Restoration of the Doubao speech synthesis model2.0 provider_code Repeated questions，Add ASR 2.0 Support

-- ==================== Doubao speech synthesis model2.0 ====================
-- Delete TTS 2.0 Providers（No separate provider is needed.）
delete from `ai_model_provider` where id = 'SYSTEM_TTS_HSDSTTS_V2';

-- ==================== Doubao voice recognition.(Streaming) ====================
-- Fix original Doubao speech recognition(Streaming)Providers，RemoveclusterFields，Addresource_idFields
UPDATE `ai_model_provider` SET `fields` = '[{"key":"appid","type":"string","label":"Application ID"},{"key":"access_token","type":"string","label":"Access token"},{"key":"boosting_table_name","type":"string","label":"Hotword file"},{"key":"correct_table_name","type":"string","label":"Replacement wordFile name"},{"key":"output_dir","type":"string","label":"Output directory"},{"key":"end_window_size","type":"number","label":"End-of-speech window (ms)"},{"key":"enable_multilingual","type":"boolean","label":"Enable multilingual recognition"},{"key":"language","type":"string","label":"Specified language code"},{"key":"resource_id","type":"string","label":"Resource ID"}]' WHERE `id` = 'SYSTEM_ASR_DoubaoStreamASR';

-- Fix original Doubao speech recognition(Streaming)Configure，RemoveclusterFields，Addresource_idDefault value
UPDATE `ai_model_config` SET `config_json` = JSON_REMOVE(JSON_SET(`config_json`, '$.resource_id', 'volc.bigasr.sauc.duration'), '$.cluster') WHERE `id` = 'ASR_DoubaoStreamASR';

-- ==================== Doubao speech recognition model2.0 ====================

-- Insert Doubao speech recognition model2.0Configure
delete from `ai_model_config` where id = 'ASR_DoubaoStreamASRV2';
INSERT INTO `ai_model_config` VALUES ('ASR_DoubaoStreamASRV2', 'ASR', 'DoubaoStreamASRV2', 'Doubao voice recognition.Model2.0', 0, 1, '{
  "type": "doubao_stream",
  "appid": "",
  "access_token": "",
  "resource_id": "volc.seedasr.sauc.duration",
  "end_window_size": 200,
  "enable_multilingual": false,
  "language": "zh-CN",
  "output_dir": "tmp/"
}', NULL, NULL, 6, NULL, NULL, NULL, NULL);

-- Doubao speech recognition model2.0Profile Note Document
UPDATE `ai_model_config` SET
`doc_link` = 'https://www.volcengine.com/docs/6561/109979',
`remark` = 'Doubao speech recognition model2.0configuration description（Volcengine-based enginesseed-asr）：
1. Visits https://www.volcengine.com/ Register and open the volcanic engine account.
2. Visits https://console.volcengine.com/speech/service/10038 Open bean-package speech recognition model2.0
3. Fetch at the bottom of the pageappidandaccess_token
4. ResourcesIDThere are two kinds.：Hourly version（volc.seedasr.sauc.duration）Co-issue（volc.seedasr.sauc.concurrent）
   - Hourly version：Fixed as：volc.seedasr.sauc.duration（Doubao speech recognition model2.0）
   - Parallel：Fixed as：volc.seedasr.sauc.concurrent（Doubao speech recognition model2.0）

Detailed Parameter Document：https://www.volcengine.com/docs/6561/109979

Attention.：
- Doubao speech recognition model2.0Usevolc.seedasr.sauc.durationResourcesID，Speech recognition with bean buns(Streaming)（volc.bigasr.sauc.duration）Different.
- Speech recognition model2.0It's cheaper.，Suggested use and distribution of resources under a high-synthesis scenarioID
' WHERE `id` = 'ASR_DoubaoStreamASRV2';
