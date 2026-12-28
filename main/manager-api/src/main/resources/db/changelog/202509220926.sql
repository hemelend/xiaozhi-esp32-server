-- Add Information Flying Voice Recognition Service Configuration
delete from `ai_model_provider` where id = 'SYSTEM_ASR_XunfeiStream';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_XunfeiStream', 'ASR', 'xunfei_stream', 'Intel Flying Voice Recognition', '[{"key":"app_id","label":"Application ID","type":"string"},{"key":"api_key","label":"API_KEY","type":"password"},{"key":"api_secret","label":"API_SECRET","type":"password"},{"key":"domain","label":"Areas of identification","type":"string"},{"key":"language","label":"IdentificationLanguage","type":"string"},{"key":"accent","label":"dialect","type":"string"},{"key":"dwa","label":"Dynamic Amendments","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"}]', 18, 1, NOW(), 1, NOW());

delete from `ai_model_config` where id = 'ASR_XunfeiStream';
INSERT INTO `ai_model_config` VALUES ('ASR_XunfeiStream', 'ASR', 'Intel Flying Voice Recognition', 'Intel Flying Voice RecognitionService', 0, 1, '{"type": "xunfei_stream", "app_id": "", "api_key": "", "api_secret": "", "domain": "slm", "language": "zh_cn", "accent": "mandarin", "dwa": "wpgs", "output_dir": "tmp/"}', 'https://www.xfyun.cn/doc/spark/spark_zh_iat.html', 'Support real-time current voice recognition，ApplicableChineseMandarin and many dialects.', 21, NULL, NULL, NULL, NULL);

-- Update a description document for the ISLM configuration
UPDATE `ai_model_config` SET
`doc_link` = 'https://www.xfyun.cn/doc/spark/spark_zh_iat.html',
`remark` = 'Information Flying Voice Recognition Configuration：
1. Open platform for login https://www.xfyun.cn/
2. Create voice recognition application acquisitionAPPID、APISecret、API key
3. Parameter Description：
   - app_id: Application ID，After creating an open platform application
   - api_key: API key，For interface recognition
   - api_secret: API key，Used to generate signatures
   - domain: Areas of identification，Defaultslm（Smart voice transfer）
   - language: Language recognition; default is zh_cn (Chinese)
   - accent: Dialect type; default is mandarin (Mandarin), and Cantonese (粤语) is supported.
   - dwa: Dynamic Amendments，Defaultwpgs（Enable dynamic correction）
   - output_dir: Audio File Output directory，Defaulttmp/
4. Support real-time stream recognition，For real-time voice interactive scenes
5. Support multiple dialects and language recognition
' WHERE `id` = 'ASR_XunfeiStream';
