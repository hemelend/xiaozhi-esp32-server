-- Add language configuration for local FunASR ASR.
UPDATE `ai_model_provider`
SET `fields` = '[{"key":"model_dir","label":"ModelContents","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"},{"key":"language","label":"IdentificationLanguage","type":"string","default":"auto"}]'
WHERE `id` = 'SYSTEM_ASR_FunASR';

UPDATE `ai_model_config`
SET `config_json` = JSON_SET(`config_json`, '$.language', 'auto')
WHERE `id` = 'ASR_FunASR'
AND JSON_EXTRACT(`config_json`, '$.language') IS NULL;

-- Update the FunASR local model configuration description to mention the language option.
UPDATE `ai_model_config`
SET `remark` = 'FunASRLocal model configuration description：
1. Store it underxiaozhi-server/models/SenseVoiceSmallContents
2. Support for Sino-Japanese Korean Voice Recognition
3. Local reasoning，No network connection required
4. Store it undertmp/Contents
5. The "language" field controls the recognition language: `auto` means automatic detection. Use `zh` to recognize Chinese, `en` for English, `ja` for Japanese, `ko` for Korean, or `yue` for Cantonese (粤语).'
WHERE `id` = 'ASR_FunASR';
