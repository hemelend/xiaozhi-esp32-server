-- Deletemodel_codeYesGizwitsTTSConfigure
DELETE FROM `ai_model_config` WHERE `model_code` = 'GizwitsTTS';

-- Remove AssociatedTTSSound Record
DELETE FROM `ai_tts_voice` WHERE `tts_model_id` = 'TTS_GizwitsTTS';
DELETE FROM `ai_tts_voice` WHERE `tts_model_id` = 'TTS_ACGNTTS';
