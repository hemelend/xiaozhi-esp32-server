-- UpdateHuoshan bidirectional-streaming TTS provider speed increase，Sound etc Configuration
UPDATE `ai_model_provider`
SET fields = '[{"key": "ws_url", "type": "string", "label": "WebSocket URL"}, {"key": "appid", "type": "string", "label": "Application ID"}, {"key": "access_token", "type": "string", "label": "Access token"}, {"key": "resource_id", "type": "string", "label": "Resource ID"}, {"key": "speaker", "type": "string", "label": "Default voice"}, {"key": "speech_rate", "type": "number", "label": "Speed(-50~100)"}, {"key": "loudness_rate", "type": "number", "label": "Volume(-50~100)"}, {"key": "pitch", "type": "number", "label": "Sound high(-12~12)"}]'
WHERE id = 'SYSTEM_TTS_HSDSTTS';

UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/speech/service/10007',
`remark` = 'Description of volcanic engine speech synthesis service configuration：
1. Visits https://www.volcengine.com/ Register and open the volcanic engine account.
2. Visits https://console.volcengine.com/speech/service/10007 Open a big voice synthesis model.，Buy sound
3. Fetch at the bottom of the pageappidandaccess_token
5. ResourcesIDFixed as：volc.service_type.10029（Big model voice synthesis and mix）
6. Speed：-50~100，If omitted，defaults to0，Valid range-50~100
7. Volume：-50~100，If omitted，defaults to0，Valid range-50~100
8. Sound high：-12~12，If omitted，defaults to0，Valid range-12~12
9. Fill in configuration file' WHERE `id` = 'TTS_HuoshanDoubleStreamTTS';
