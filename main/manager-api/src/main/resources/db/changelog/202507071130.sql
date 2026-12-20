-- Add Alibaba Cloud Streaming ASRProviders
delete from `ai_model_provider` where id = 'SYSTEM_ASR_AliyunStreamASR';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_AliyunStreamASR', 'ASR', 'aliyun_stream', 'Alibaba CloudSpeech recognition(Streaming)', '[{"key":"appkey","label":"Application AppKey","type":"string"},{"key":"token","label":"Temporary token","type":"string"},{"key":"access_key_id","label":"AccessKey ID","type":"string"},{"key":"access_key_secret","label":"AccessKey Secret","type":"string"},{"key":"host","label":"Service Address","type":"string"},{"key":"max_sentence_silence","label":"Inactivity timeout","type":"number"},{"key":"output_dir","label":"Output directory","type":"string"}]', 6, 1, NOW(), 1, NOW());

-- Add Alibaba Cloud Streaming ASRModel Configuration
delete from `ai_model_config` where id = 'ASR_AliyunStreamASR';
INSERT INTO `ai_model_config` VALUES ('ASR_AliyunStreamASR', 'ASR', 'AliyunStreamASR', 'Alibaba CloudSpeech recognition(Streaming)', 0, 1, '{\"type\": \"aliyun_stream\", \"appkey\": \"\", \"token\": \"\", \"access_key_id\": \"\", \"access_key_secret\": \"\", \"host\": \"nls-gateway-cn-shanghai.aliyuncs.com\", \"max_sentence_silence\": 800, \"output_dir\": \"tmp/\"}', NULL, NULL, 8, NULL, NULL, NULL, NULL);

-- Update Alibaba Cloud Streaming ASRconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://nls-portal.console.aliyun.com/',
`remark` = 'Alibaba Cloud Streaming ASRconfiguration description：
1. Alibaba Cloud ASRAnd Aliyun.(Streaming)ASRThe difference is...：Alibaba Cloud ASRIt's a one-off recognition.，Alibaba Cloud (Streaming)ASRIt's real-time stream recognition.
2. Streaming ASRWith lower delay and better real time，Fit to voice interactive scene
3. Need to create applications and access authentication information on the ARIAB
4. Support Chinese live voice recognition，Supporting Punctuation Forecast and Countertext Normalization
5. Network connection required，Save Output File Intmp/Contents
Application steps：
1. Visits https://nls-portal.console.aliyun.com/ Launch smart voice interactive service
2. Visits https://nls-portal.console.aliyun.com/applist Create Item and Fetchappkey
3. Visits https://nls-portal.console.aliyun.com/overview Get temporarytoken（or Configureaccess_key_idandaccess_key_secretAutoAcquire）
4. If necessarytokenManagement，Suggested Configurationaccess_key_idandaccess_key_secret
5. max_sentence_silenceParameter Control Silence threshold Time（milliseconds），Default800ms
If you need to know more about the parameter configuration，Please.：https://help.aliyun.com/zh/isi/developer-reference/real-time-speech-recognition
' WHERE `id` = 'ASR_AliyunStreamASR';
