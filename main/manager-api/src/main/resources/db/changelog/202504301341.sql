update `ai_model_provider` set `fields` =
'[{"key": "api_url","label": "APIAddress","type": "string"},{"key": "voice","label": "Voice","type": "string"},{"key": "output_dir","label": "Output directory","type": "string"},{"key": "authorization","label": "Authorization","type": "string"},{"key": "appid","label": "Application ID","type": "string"},{"key": "access_token","label": "Access token","type": "string"},{"key": "cluster","label": "Cluster","type": "string"},{"key": "speed_ratio","label": "Speed","type": "number"},{"key": "volume_ratio","label": "Volume","type": "number"},{"key": "pitch_ratio","label": "Sound high","type": "number"}]'
where `id` = 'SYSTEM_TTS_doubao';

-- Add AliyunASRProviders
delete from `ai_model_provider` where `id` = 'SYSTEM_ASR_AliyunASR';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_AliyunASR', 'ASR', 'aliyun', 'Alibaba CloudSpeech recognition', '[{"key":"appkey","label":"Application AppKey","type":"string"},{"key":"token","label":"Temporary token","type":"string"},{"key":"access_key_id","label":"AccessKey ID","type":"string"},{"key":"access_key_secret","label":"AccessKey Secret","type":"string"},{"key":"output_dir","label":"Output directory","type":"string"}]', 5, 1, NOW(), 1, NOW());

-- Add AliyunASRModel Configuration
delete from `ai_model_config` where `id` = 'ASR_AliyunASR';
INSERT INTO `ai_model_config` VALUES ('ASR_AliyunASR', 'ASR', 'AliyunASR', 'Alibaba CloudSpeech recognition', 0, 1, '{\"type\": \"aliyun\", \"appkey\": \"\", \"token\": \"\", \"access_key_id\": \"\", \"access_key_secret\": \"\", \"output_dir\": \"tmp/\"}', NULL, NULL, 6, NULL, NULL, NULL, NULL);

-- Update AliyunASRDescription document for model configuration
UPDATE `ai_model_config` SET
`doc_link` = 'https://nls-portal.console.aliyun.com/',
`remark` = 'Alibaba Cloud ASRconfiguration description：
1. Visits https://nls-portal.console.aliyun.com/ Open service.
2. Visits https://nls-portal.console.aliyun.com/applist Accessappkey
3. Visits https://nls-portal.console.aliyun.com/overview Access token
4. Accessaccess_key_idandaccess_key_secret
5. Fill in configuration file' WHERE `id` = 'ASR_AliyunASR';

-- Insert solidware type dictionary type
delete from `sys_dict_type` where `id` = 101;
INSERT INTO `sys_dict_type` (`id`, `dict_type`, `dict_name`, `remark`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
(101, 'FIRMWARE_TYPE', 'FirmwareType', 'FirmwareTypeDictionary', 0, 1, NOW(), 1, NOW());

-- Insert solidware type dictionary data
delete from `sys_dict_data` where `dict_type_id` = 101;
INSERT INTO `sys_dict_data` (`id`, `dict_type_id`, `dict_label`, `dict_value`, `remark`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
(101001, 101, 'New version of the board.（WiFi）', 'bread-compact-wifi', 'New version of the board.（WiFi）', 1, 1, NOW(), 1, NOW()),
(101002, 101, 'New version of the board.（WiFi）+ LCD', 'bread-compact-wifi-lcd', 'New version of the board.（WiFi）+ LCD', 2, 1, NOW(), 1, NOW()),
(101003, 101, 'New version of the board.（ML307 AT）', 'bread-compact-ml307', 'New version of the board.（ML307 AT）', 3, 1, NOW(), 1, NOW()),
(101004, 101, 'Breadboard（WiFi） ESP32 DevKit', 'bread-compact-esp32', 'Breadboard（WiFi） ESP32 DevKit', 4, 1, NOW(), 1, NOW()),
(101005, 101, 'Breadboard（WiFi+ LCD） ESP32 DevKit', 'bread-compact-esp32-lcd', 'Breadboard（WiFi+ LCD） ESP32 DevKit', 5, 1, NOW(), 1, NOW()),
(101006, 101, 'DFRobot Okay.EmptyBoard k10', 'df-k10', 'DFRobot Okay.EmptyBoard k10', 6, 1, NOW(), 1, NOW()),
(101007, 101, 'ESP32 CGC', 'esp32-cgc', 'ESP32 CGC', 7, 1, NOW(), 1, NOW()),
(101008, 101, 'ESP BOX 3', 'esp-box-3', 'ESP BOX 3', 8, 1, NOW(), 1, NOW()),
(101009, 101, 'ESP BOX', 'esp-box', 'ESP BOX', 9, 1, NOW(), 1, NOW()),
(101010, 101, 'ESP BOX Lite', 'esp-box-lite', 'ESP BOX Lite', 10, 1, NOW(), 1, NOW()),
(101011, 101, 'Kevin Box 1', 'kevin-box-1', 'Kevin Box 1', 11, 1, NOW(), 1, NOW()),
(101012, 101, 'Kevin Box 2', 'kevin-box-2', 'Kevin Box 2', 12, 1, NOW(), 1, NOW()),
(101013, 101, 'Kevin C3', 'kevin-c3', 'Kevin C3', 13, 1, NOW(), 1, NOW()),
(101014, 101, 'Kevin SP V3Development Board', 'kevin-sp-v3-dev', 'Kevin SP V3Development Board', 14, 1, NOW(), 1, NOW()),
(101015, 101, 'Kevin SP V4Development Board', 'kevin-sp-v4-dev', 'Kevin SP V4Development Board', 15, 1, NOW(), 1, NOW()),
(101016, 101, 'Fishhawk Technology3.13LCDDevelopment Board', 'kevin-yuying-313lcd', 'Fishhawk Technology3.13LCDDevelopment Board', 16, 1, NOW(), 1, NOW()),
(101017, 101, 'Create·Combaters.ESP32-S3Development Board', 'lichuang-dev', 'Create·Combaters.ESP32-S3Development Board', 17, 1, NOW(), 1, NOW()),
(101018, 101, 'Create·Combaters.ESP32-C3Development Board', 'lichuang-c3-dev', 'Create·Combaters.ESP32-C3Development Board', 18, 1, NOW(), 1, NOW()),
(101019, 101, 'Magic button. Magiclick_2.4', 'magiclick-2p4', 'Magic button. Magiclick_2.4', 19, 1, NOW(), 1, NOW()),
(101020, 101, 'Magic button. Magiclick_2.5', 'magiclick-2p5', 'Magic button. Magiclick_2.5', 20, 1, NOW(), 1, NOW()),
(101021, 101, 'Magic button. Magiclick_C3', 'magiclick-c3', 'Magic button. Magiclick_C3', 21, 1, NOW(), 1, NOW()),
(101022, 101, 'Magic button. Magiclick_C3_v2', 'magiclick-c3-v2', 'Magic button. Magiclick_C3_v2', 22, 1, NOW(), 1, NOW()),
(101023, 101, 'M5Stack CoreS3', 'm5stack-core-s3', 'M5Stack CoreS3', 23, 1, NOW(), 1, NOW()),
(101024, 101, 'AtomS3 + Echo Base', 'atoms3-echo-base', 'AtomS3 + Echo Base', 24, 1, NOW(), 1, NOW()),
(101025, 101, 'AtomS3R + Echo Base', 'atoms3r-echo-base', 'AtomS3R + Echo Base', 25, 1, NOW(), 1, NOW()),
(101026, 101, 'AtomS3R CAM/M12 + Echo Base', 'atoms3r-cam-m12-echo-base', 'AtomS3R CAM/M12 + Echo Base', 26, 1, NOW(), 1, NOW()),
(101027, 101, 'AtomMatrix + Echo Base', 'atommatrix-echo-base', 'AtomMatrix + Echo Base', 27, 1, NOW(), 1, NOW()),
(101028, 101, 'Brother Shrimp. Mini C3', 'xmini-c3', 'Brother Shrimp. Mini C3', 28, 1, NOW(), 1, NOW()),
(101029, 101, 'ESP32S3_KORVO2_V3Development Board', 'esp32s3-korvo2-v3', 'ESP32S3_KORVO2_V3Development Board', 29, 1, NOW(), 1, NOW()),
(101030, 101, 'ESP-SparkBotDevelopment Board', 'esp-sparkbot', 'ESP-SparkBotDevelopment Board', 30, 1, NOW(), 1, NOW()),
(101031, 101, 'ESP-Spot-S3', 'esp-spot-s3', 'ESP-Spot-S3', 31, 1, NOW(), 1, NOW()),
(101032, 101, 'Waveshare ESP32-S3-Touch-AMOLED-1.8', 'esp32-s3-touch-amoled-1.8', 'Waveshare ESP32-S3-Touch-AMOLED-1.8', 32, 1, NOW(), 1, NOW()),
(101033, 101, 'Waveshare ESP32-S3-Touch-LCD-1.85C', 'esp32-s3-touch-lcd-1.85c', 'Waveshare ESP32-S3-Touch-LCD-1.85C', 33, 1, NOW(), 1, NOW()),
(101034, 101, 'Waveshare ESP32-S3-Touch-LCD-1.85', 'esp32-s3-touch-lcd-1.85', 'Waveshare ESP32-S3-Touch-LCD-1.85', 34, 1, NOW(), 1, NOW()),
(101035, 101, 'Waveshare ESP32-S3-Touch-LCD-1.46', 'esp32-s3-touch-lcd-1.46', 'Waveshare ESP32-S3-Touch-LCD-1.46', 35, 1, NOW(), 1, NOW()),
(101036, 101, 'Waveshare ESP32-S3-Touch-LCD-3.5', 'esp32-s3-touch-lcd-3.5', 'Waveshare ESP32-S3-Touch-LCD-3.5', 36, 1, NOW(), 1, NOW()),
(101037, 101, 'Potatoes.', 'tudouzi', 'Potatoes.', 37, 1, NOW(), 1, NOW()),
(101038, 101, 'LILYGO T-Circle-S3', 'lilygo-t-circle-s3', 'LILYGO T-Circle-S3', 38, 1, NOW(), 1, NOW()),
(101039, 101, 'LILYGO T-CameraPlus-S3', 'lilygo-t-cameraplus-s3', 'LILYGO T-CameraPlus-S3', 39, 1, NOW(), 1, NOW()),
(101040, 101, 'Movecall Moji XiaozhiAIDerivative Version', 'movecall-moji-esp32s3', 'Movecall Moji XiaozhiAIDerivative Version', 40, 1, NOW(), 1, NOW()),
(101041, 101, 'Movecall CuiCan Yeah.·AIThe locket.', 'movecall-cuican-esp32s3', 'Movecall CuiCan Yeah.·AIThe locket.', 41, 1, NOW(), 1, NOW()),
(101042, 101, 'Nice atom.DNESP32S3Development Board', 'atk-dnesp32s3', 'Nice atom.DNESP32S3Development Board', 42, 1, NOW(), 1, NOW()),
(101043, 101, 'Nice atom.DNESP32S3-BOX', 'atk-dnesp32s3-box', 'Nice atom.DNESP32S3-BOX', 43, 1, NOW(), 1, NOW()),
(101044, 101, 'Dodo board.CHATX(wifi)', 'du-chatx', 'Dodo board.CHATX(wifi)', 44, 1, NOW(), 1, NOW()),
(101045, 101, 'Too little.esp32s3', 'taiji-pi-s3', 'Too little.esp32s3', 45, 1, NOW(), 1, NOW()),
(101046, 101, 'None"Technology"0.85(WIFI)', 'xingzhi-cube-0.85tft-wifi', 'None"Technology"0.85(WIFI)', 46, 1, NOW(), 1, NOW()),
(101047, 101, 'None"Technology"0.85(ML307)', 'xingzhi-cube-0.85tft-ml307', 'None"Technology"0.85(ML307)', 47, 1, NOW(), 1, NOW()),
(101048, 101, 'None"Technology"0.96(WIFI)', 'xingzhi-cube-0.96oled-wifi', 'None"Technology"0.96(WIFI)', 48, 1, NOW(), 1, NOW()),
(101049, 101, 'None"Technology"0.96(ML307)', 'xingzhi-cube-0.96oled-ml307', 'None"Technology"0.96(ML307)', 49, 1, NOW(), 1, NOW()),
(101050, 101, 'None"Technology"1.54(WIFI)', 'xingzhi-cube-1.54tft-wifi', 'None"Technology"1.54(WIFI)', 50, 1, NOW(), 1, NOW()),
(101051, 101, 'None"Technology"1.54(ML307)', 'xingzhi-cube-1.54tft-ml307', 'None"Technology"1.54(ML307)', 51, 1, NOW(), 1, NOW()),
(101052, 101, 'SenseCAP Watcher', 'sensecap-watcher', 'SenseCAP Watcher', 52, 1, NOW(), 1, NOW()),
(101053, 101, 'Four BogeysAIThe companion box.', 'doit-s3-aibox', 'Four BogeysAIThe companion box.', 53, 1, NOW(), 1, NOW()),
(101054, 101, 'control·Youth', 'mixgo-nova', 'control·Youth', 54, 1, NOW(), 1, NOW());
