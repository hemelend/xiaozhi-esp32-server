-- UpdateEdgeTTSSupply speed increase、Sound、Volume Configuration
UPDATE `ai_model_provider`
SET fields = '[{"key":"voice","label":"Voice","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"},{"key":"rate","label":"Speed(-100~100)","type":"number"},{"key":"volume","label":"Volume(0~100)","type":"number"},{"key":"pitch","label":"Sound(-100~100)","type":"number"}]'
WHERE id = 'SYSTEM_TTS_edge';

UPDATE `ai_model_config` SET
`remark` = 'EdgeTTSconfiguration description：
1. Use MicrosoftEdge TTSServices
2. Supporting multilingualism and sound
3. Free use，No registration required
4. Network connection required
5. Save Output File Intmp/Contents
6. Speed：-100~100，0For normal speed
7. Volume：0~100，50As Normal Volume
8. Sound：-100~100，0To Normal Sound' WHERE `id` = 'TTS_EdgeTTS';
