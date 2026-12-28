-- VOSK ASRModel provider
delete from `ai_model_provider` where id = 'SYSTEM_ASR_VoskASR';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_VoskASR', 'ASR', 'vosk', 'VOSKOfflineSpeech recognition', '[{"key": "model_path", "type": "string", "label": "ModelPath"}, {"key": "output_dir", "type": "string", "label": "Output directory"}]', 11, 1, NOW(), 1, NOW());

-- VOSK ASRModel Configuration
delete from `ai_model_config` where id = 'ASR_VoskASR';
INSERT INTO `ai_model_config` VALUES ('ASR_VoskASR', 'ASR', 'VoskASR', 'VOSKOfflineSpeech recognition', 0, 1, '{\"type\": \"vosk\", \"model_path\": \"\", \"output_dir\": \"tmp/\"}', NULL, NULL, 11, NULL, NULL, NULL, NULL);

-- UpdateVOSK ASRconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://alphacephei.com/vosk/',
`remark` = 'VOSK ASRconfiguration description：
1. VOSKIt's an offline voice recognition. Library，Supporting multilingualism
2. Download model file first：https://alphacephei.com/vosk/models
3. Recommended use of Chinese modelvosk-model-small-cn-0.22orvosk-model-cn-0.22
4. Run completely offline，No network connection required
5. Save Output File Intmp/Contents
Use steps：
1. Visits https://alphacephei.com/vosk/models Download Chinese Model
2. Depression model file to project directorymodels/vosk/Folder
3. Specify the right model path in the configuration
4. Attention.：VOSKChinese Model Output without Punctuation，There's always room between words and words.
' WHERE `id` = 'ASR_VoskASR';
