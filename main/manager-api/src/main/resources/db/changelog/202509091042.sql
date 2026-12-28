-- Remove non-flowMiniMax TTSConfigure，Keep fluent version

-- Remove old non-flowMiniMax TTSModel Configuration
DELETE FROM `ai_model_config` WHERE `id` = 'TTS_MinimaxTTS';

-- Remove old non-flowMiniMax TTSSupply Configuration
DELETE FROM `ai_model_provider` WHERE `id` = 'SYSTEM_TTS_minimax';

-- Remove old non-flowMiniMax TTSSound Configuration
DELETE FROM `ai_tts_voice` WHERE `tts_model_id` = 'TTS_MinimaxTTS';
