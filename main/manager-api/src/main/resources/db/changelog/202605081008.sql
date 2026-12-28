-- Deleteprovider_codeYeslinkeraiVendor configuration
DELETE FROM `ai_model_provider` WHERE `provider_code` = 'linkerai';

-- Deletemodel_codeYesLinkeraiTTSModel Configuration
DELETE FROM `ai_model_config` WHERE `model_code` = 'LinkeraiTTS';

-- DeleteLinkeraiTTSAssociatedTTSSound Record
DELETE FROM `ai_tts_voice` WHERE `tts_model_id` = 'TTS_LinkeraiTTS';
