-- Update QueueTTSSupply Configuration，Increasespeed、volumeandformatParameters
UPDATE `ai_model_provider`
SET fields = '[{"key":"appid","label":"Application ID","type":"string"},{"key":"secret_id","label":"Secret ID","type":"string"},{"key":"secret_key","label":"Secret key","type":"string"},{"key":"format","label":"Audio format","type":"string"},{"key":"speed","label":"Speed","type":"number"},{"key":"volume","label":"Volume","type":"number"},{"key":"output_dir","label":"Output directory","type":"string"},{"key":"voice","label":"Voice ID","type":"string"},{"key":"region","label":"Region","type":"string"}]'
WHERE id = 'SYSTEM_TTS_TencentTTS';

-- Update QueueTTSModel Configuration，IncreasespeedandvolumeParameters，Description of additional parameters
UPDATE `ai_model_config` SET
    `config_json` = JSON_SET(`config_json`, '$.speed', 0, '$.volume', 0),
    `remark` = 'Question.TTSconfiguration description：
1. Need to open a smart voice interactive service on the telecommunication cloud platform
2. Support multiple sound，Current Configuration Use101001
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://console.cloud.tencent.com/cam/capi Get Keys
2. Visits https://console.cloud.tencent.com/tts/resourcebundle Access to free resources
3. Create a new application
4. Accessappid、secret_idandsecret_key
5. Fill in configuration file
Audio Arguments：
- format: Audio Format，Supportpcm、wav、mp3
- speed: Speed，Scope-2~6，Default0
- volume: Volume，Scope-10~10，Default0'
WHERE `id` = 'TTS_TencentTTS';

-- UpdateCozeCnTTSSupply Configuration，Increasespeedandloudness_rateParameters
UPDATE `ai_model_provider`
SET fields = '[{"key":"voice","label":"Voice","type":"string"},{"key":"access_token","label":"Access token","type":"string"},{"key":"speed","label":"Speed","type":"number"},{"key":"loudness_rate","label":"Volume Gain","type":"number"},{"key":"output_dir","label":"Output directory","type":"string"},{"key":"response_format","label":"ResponseFormat","type":"string"}]'
WHERE id = 'SYSTEM_TTS_cozecn';

-- UpdateCozeCnTTSModel Configuration，Increasespeedandloudness_rateParameters，Description of additional parameters
UPDATE `ai_model_config` SET
    `config_json` = JSON_SET(`config_json`, '$.speed', 1, '$.loudness_rate', 0),
    `remark` = 'CozeChinese Synth configuration description：
1. Visits https://www.coze.cn/ Register and Login
2. Create application and fetchaccess_token
3. Select the appropriate toneID
Audio Arguments：
- response_format: Audio Format，Supportpcm、wav、mp3
- speed: Speed，Scope0.5~2，Default1
- loudness_rate: Volume Gain，Scope-50~100，Default0'
WHERE `id` = 'TTS_CozeCnTTS';
