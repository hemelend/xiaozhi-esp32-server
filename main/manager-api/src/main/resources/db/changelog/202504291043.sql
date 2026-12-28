-- Add the FunASR speech-recognition model provider and configuration.
DELETE FROM `ai_model_provider` WHERE `id` = 'SYSTEM_ASR_FunASRServer';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_ASR_FunASRServer', 'ASR', 'fun_server', 'FunASRServiceSpeech recognition', '[{"key":"host","label":"Service Address","type":"string"},{"key":"port","label":"PortNo. No.","type":"number"}]', 4, 1, NOW(), 1, NOW());

DELETE FROM `ai_model_config` WHERE `id` = 'ASR_FunASRServer';
INSERT INTO `ai_model_config` VALUES ('ASR_FunASRServer', 'ASR', 'FunASRServer', 'FunASRServiceSpeech recognition', 0, 1, '{\"type\": \"fun_server\", \"host\": \"127.0.0.1\", \"port\": 10096}', NULL, NULL, 5, NULL, NULL, NULL, NULL);

-- Change the remark column type in the ai_model_config table to TEXT.
ALTER TABLE `ai_model_config` MODIFY COLUMN `remark` TEXT COMMENT 'Remarks';

-- Update the ASR model configuration descriptions.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/modelscope/FunASR/blob/main/runtime/docs/SDK_advanced_guide_online_zh.md',
`remark` = 'Independent deploymentFunASR，UseFunASRYes.APIServices，Just five words.
First sentence：mkdir -p ./funasr-runtime-resources/models
Second sentence：sudo docker run -d -p 10096:10095 --privileged=true -v $PWD/funasr-runtime-resources/models:/workspace/models registry.cn-hangzhou.aliyuncs.com/funasr_repo/funasr:funasr-runtime-sdk-online-cpu-0.1.12
The last sentence will enter the container.，Continue the third sentence.：cd FunASR/runtime
Do not quit the container，Continue the fourth sentence in the container：nohup bash run_server_2pass.sh --download-model-dir /workspace/models --vad-dir damo/speech_fsmn_vad_zh-cn-16k-common-onnx --model-dir damo/speech_paraformer-large-vad-punc_asr_nat-zh-cn-16k-common-vocab8404-onnx  --online-model-dir damo/speech_paraformer-large_asr_nat-zh-cn-16k-common-vocab8404-online-onnx  --punc-dir damo/punc_ct-transformer_zh-cn-common-vad_realtime-vocab272727-onnx --lm-dir damo/speech_ngram_lm_zh-cn-ai-wesp-fst --itn-dir thuduj12/fst_itn_zh --hotword /workspace/models/hotwords.txt > log.txt 2>&1 &
The last sentence will enter the container.，Continue the fifth sentence.：tail -f log.txt
After the implementation of the fifth sentence，You'll see the model download log.，You can connect after download.
Use aboveCPUInference，If there is.GPU，Detailed references：https://github.com/modelscope/FunASR/blob/main/runtime/docs/SDK_advanced_guide_online_zh.md' WHERE `id` = 'ASR_FunASRServer';

-- Update the FunASR local model configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/modelscope/FunASR',
`remark` = 'FunASRLocal model configuration description：
1. Store it underxiaozhi-server/models/SenseVoiceSmallContents
2. Support for Sino-Japanese Korean Voice Recognition
3. Local reasoning，No network connection required
4. Store it undertmp/Contents' WHERE `id` = 'ASR_FunASR';

-- Update the SherpaASR configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/k2-fsa/sherpa-onnx',
`remark` = 'SherpaASRconfiguration description：
1. Automatically download model files to run-timemodels/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17Contents
2. Supporting Chinese、English、Japanese、Korean、In several languages, including French
3. Local reasoning，No network connection required
4. Save Output File Intmp/Contents' WHERE `id` = 'ASR_SherpaASR';

-- Update the Doubao ASR configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/speech/app',
`remark` = 'Doubao ASRconfiguration description：
1. Need to create applications and access the volcano engine consoleappidandaccess_token
2. Chinese Voice Recognition Support
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://console.volcengine.com/speech/app
2. Create a new application
3. Accessappidandaccess_token
4. Fill in configuration file' WHERE `id` = 'ASR_DoubaoASR';

-- Update the Tencent ASR configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.cloud.tencent.com/cam/capi',
`remark` = 'Question.ASRconfiguration description：
1. Need to create applications and access the telecommunication cloud consoleappid、secret_idandsecret_key
2. Chinese Voice Recognition Support
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://console.cloud.tencent.com/cam/capi Get Keys
2. Visits https://console.cloud.tencent.com/asr/resourcebundle Access to free resources
3. Accessappid、secret_idandsecret_key
4. Fill in configuration file' WHERE `id` = 'ASR_TencentASR';

-- Update the TTS model configuration descriptions.
-- EdgeTTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/rany2/edge-tts',
`remark` = 'EdgeTTSconfiguration description：
1. Use MicrosoftEdge TTSServices
2. Supporting multilingualism and sound
3. Free use，No registration required
4. Network connection required
5. Save Output File Intmp/Contents' WHERE `id` = 'TTS_EdgeTTS';

-- Doubao TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/speech/service/8',
`remark` = 'Doubao TTSconfiguration description：
1. Visits https://console.volcengine.com/speech/service/8
2. Need to create applications and access the volcano engine consoleappidandaccess_token
3. Mountain engine voice has to buy money.，Start price30Dollar，Yes.100It's both.。If only for free.2Parallel，I'll report regularly.ttsError
4. After purchase of services，After buying free voice，It could take about half an hour.，Store it under。
5. Fill in configuration file' WHERE `id` = 'TTS_DoubaoTTS';

-- SiliconFlow TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://cloud.siliconflow.cn/account/ak',
`remark` = 'Silicon flowTTSconfiguration description：
1. Visits https://cloud.siliconflow.cn/account/ak
2. Register and AccessAPI key
3. Fill in configuration file' WHERE `id` = 'TTS_CosyVoiceSiliconflow';

-- Coze Chinese TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://www.coze.cn/open/oauth/pats',
`remark` = 'Coze Chinese TTS configuration description:
1. Visits https://www.coze.cn/open/oauth/pats
2. Fetch personal tokens
3. Fill in configuration file' WHERE `id` = 'TTS_CozeCnTTS';

-- FishSpeech configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/fishaudio/fish-speech',
`remark` = 'FishSpeechconfiguration description：
1. Local deployment requiredFishSpeechServices
2. Support custom sound
3. Local reasoning，No network connection required
4. Save Output File Intmp/Contents
5. Run service example command：python -m tools.api_server --listen 0.0.0.0:8080 --llama-checkpoint-path "checkpoints/fish-speech-1.5" --decoder-checkpoint-path "checkpoints/fish-speech-1.5/firefly-gan-vq-fsq-8x1024-21hz-generator.pth" --decoder-config-name firefly_gan_vq --compile' WHERE `id` = 'TTS_FishSpeech';

-- GPT-SoVITS V2 configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/RVC-Boss/GPT-SoVITS',
`remark` = 'GPT-SoVITS V2configuration description：
1. Local deployment requiredGPT-SoVITSServices
2. Support custom sound cloning
3. Local reasoning，No network connection required
4. Save Output File Intmp/Contents
Deployment steps：
1. Run service example command：python api_v2.py -a 127.0.0.1 -p 9880 -c GPT_SoVITS/configs/demo.yaml' WHERE `id` = 'TTS_GPT_SOVITS_V2';

-- GPT-SoVITS V3 configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/RVC-Boss/GPT-SoVITS',
`remark` = 'GPT-SoVITS V3configuration description：
1. Local deployment requiredGPT-SoVITS V3Services
2. Support custom sound cloning
3. Local reasoning，No network connection required
4. Save Output File Intmp/Contents' WHERE `id` = 'TTS_GPT_SOVITS_V3';

-- MiniMax TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://platform.minimaxi.com/',
`remark` = 'MiniMax TTSconfiguration description：
1. Yes.MiniMaxPlatform creates and fills accounts
2. Support multiple sound，Current Configuration Usefemale-shaonv
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://platform.minimaxi.com/ Registered account number
2. Visits https://platform.minimaxi.com/user-center/payment/balance Fill
3. Visits https://platform.minimaxi.com/user-center/basic-information Accessgroup_id
4. Visits https://platform.minimaxi.com/user-center/basic-information/interface-key Accessapi_key
5. Fill in configuration file' WHERE `id` = 'TTS_MinimaxTTS';

-- Alibaba Cloud TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://nls-portal.console.aliyun.com/',
`remark` = 'Alibaba Cloud TTSconfiguration description：
1. Need to open a smart voice interactive service on the Alarion platform.
2. Support multiple sound，Current Configuration Usexiaoyun
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://nls-portal.console.aliyun.com/ Open service.
2. Visits https://nls-portal.console.aliyun.com/applist Accessappkey
3. Visits https://nls-portal.console.aliyun.com/overview Access token
4. Fill in configuration file
Attention.：tokenIt's temporary.24Hours effective.，Long-term use needs configurationaccess_key_idandaccess_key_secret' WHERE `id` = 'TTS_AliyunTTS';

-- Tencent TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.cloud.tencent.com/cam/capi',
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
5. Fill in configuration file' WHERE `id` = 'TTS_TencentTTS';

-- 302AI TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://dash.302.ai/',
`remark` = '302AI TTSconfiguration description：
1. Yes.302Platform creates accounts and accesssAPI key
2. Support multiple sound，The current configuration uses the bay's small sound
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://dash.302.ai/ Registered account number
2. Visits https://dash.302.ai/apis/list AccessAPI key
3. Fill in configuration file
Price：$35/Millions of characters' WHERE `id` = 'TTS_TTS302AI';

-- Gizwits TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://agentrouter.gizwitsapi.com/panel/token',
`remark` = 'Smart cloudTTSconfiguration description：
1. Needed to get on Smart Cloud platformAPI key
2. Support multiple sound，The current configuration uses the bay's small sound
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://agentrouter.gizwitsapi.com/panel/token AccessAPI key
2. Fill in configuration file
Attention.：The first 10,000 registered users，To be sent5Amount of experience' WHERE `id` = 'TTS_GizwitsTTS';

-- ACGN TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://acgn.ttson.cn/',
`remark` = 'ACGN TTSconfiguration description：
1. Yes.ttsonPlatform purchasetoken
2. Support multiple role sound，Current Configuration Use RoleID：1695
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://acgn.ttson.cn/ View Role List
2. Visits www.ttson.cn Purchasetoken
3. Fill in configuration file
Please submit questions to the websiteqq' WHERE `id` = 'TTS_ACGNTTS';

-- OpenAI TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://platform.openai.com/api-keys',
`remark` = 'OpenAI TTSconfiguration description：
1. Yes.OpenAIPlatform AccessAPI key
2. Support multiple sound，Current Configuration Useonyx
3. Network connection required
4. Save Output File Intmp/Contents
Application steps：
1. Visits https://platform.openai.com/api-keys AccessAPI key
2. Fill in configuration file
Attention.：Domestic use of proxy visits' WHERE `id` = 'TTS_OpenAITTS';

-- Custom TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = NULL,
`remark` = 'CustomTTSconfiguration description：
1. Support customTTSInterface services
2. UseGETModular request
3. Network connection required
4. Save Output File Intmp/Contents
configuration description：
1. Yes.paramsMedium Configure Request Parameters
2. Yes.headersCenter Configure Request Header
3. Setback Audio Format' WHERE `id` = 'TTS_CustomTTS';

-- Volcengine edge-model gateway TTS configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/vei/aigateway/',
`remark` = 'Large Model Gateway for Volcengine Engine EdgeTTSconfiguration description：
1. Visits https://console.volcengine.com/vei/aigateway/
2. Create gateway access key，Search and Check Doubao-Text-to-speech
3. Use if neededLLM，Check Together Doubao-pro-32k-functioncall
4. Visits https://console.volcengine.com/vei/aigateway/tokens-list Get Keys
5. Fill in configuration file
Sound List Reference：https://www.volcengine.com/docs/6561/1257544' WHERE `id` = 'TTS_VolcesAiGatewayTTS';

-- Update the LLM model configuration descriptions.
-- ChatGLM configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://bigmodel.cn/usercenter/proj-mgmt/apikeys',
`remark` = 'ChatGLMconfiguration description：
1. Visits https://bigmodel.cn/usercenter/proj-mgmt/apikeys
2. Register and AccessAPI key
3. Fill in configuration file' WHERE `id` = 'LLM_ChatGLMLLM';

-- Ollama configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://ollama.com/',
`remark` = 'Ollamaconfiguration description：
1. InstallOllamaServices
2. Run Command：ollama pull qwen2.5
3. Make sure the service runs onhttp://localhost:11434' WHERE `id` = 'LLM_OllamaLLM';

-- Qwen configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://bailian.console.aliyun.com/?apiKey=1#/api-key',
`remark` = 'General Query Profile：
1. Visits https://bailian.console.aliyun.com/?apiKey=1#/api-key
2. AccessAPI key
3. Fill in configuration file，Current Configuration Useqwen-turboModel
4. Supports custom parameters：temperature=0.7, max_tokens=500, top_p=1, top_k=50' WHERE `id` = 'LLM_AliLLM';

-- Model Studio configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://bailian.console.aliyun.com/?apiKey=1#/api-key',
`remark` = 'Description of the generic encyclopedia configuration：
1. Visits https://bailian.console.aliyun.com/?apiKey=1#/api-key
2. Accessapp_idandapi_key
3. Fill in configuration file' WHERE `id` = 'LLM_AliAppLLM';

-- Doubao LLM configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/ark/region:ark+cn-beijing/openManagement',
`remark` = 'Description of the Doubao model：
1. Visits https://console.volcengine.com/ark/region:ark+cn-beijing/openManagement
2. OpenDoubao-1.5-proServices
3. Visits https://console.volcengine.com/ark/region:ark+cn-beijing/apiKey AccessAPI key
4. Fill in configuration file
5. Current suggested usedoubao-1-5-pro-32k-250115
Attention.：It's free.500000token' WHERE `id` = 'LLM_DoubaoLLM';

-- DeepSeek configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://platform.deepseek.com/',
`remark` = 'DeepSeekconfiguration description：
1. Visits https://platform.deepseek.com/
2. Register and AccessAPI key
3. Fill in configuration file' WHERE `id` = 'LLM_DeepSeekLLM';

-- Dify configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://cloud.dify.ai/',
`remark` = 'Difyconfiguration description：
1. Visits https://cloud.dify.ai/
2. Register and AccessAPI key
3. Fill in configuration file
4. Support for multiple modes of dialogue：workflows/run, chat-messages, completion-messages
5. The role definition set by the platform will expire，Yes.DifyConsole Settings
Attention.：Proposed use of locally deployedDifyInterface，Access to public cloud interfaces may be limited in parts of the country' WHERE `id` = 'LLM_DifyLLM';

-- Gemini configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://aistudio.google.com/apikey',
`remark` = 'Geminiconfiguration description：
1. Use GoogleGemini APIServices
2. Current Configuration Usegemini-2.0-flashModel
3. Network connection required
4. Support configuration agent
Application steps：
1. Visits https://aistudio.google.com/apikey
2. CreateAPI key
3. Fill in configuration file
Attention.：If used in China，Please comply.《Interim approach to the management of generated artificial intelligence services》' WHERE `id` = 'LLM_GeminiLLM';

-- Coze configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://www.coze.cn/open/oauth/pats',
`remark` = 'Cozeconfiguration description：
1. UseCozePlatform services
2. Yes.bot_id、user_idPersonal tokens
3. Network connection required
Application steps：
1. Visits https://www.coze.cn/open/oauth/pats
2. Fetch personal tokens
3. Manual Calculatingbot_idanduser_id
4. Fill in configuration file' WHERE `id` = 'LLM_CozeLLM';

-- LM Studio configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://lmstudio.ai/',
`remark` = 'LM Studioconfiguration description：
1. Locally deployedLM StudioServices
2. Current Configuration Usedeepseek-r1-distill-llama-8b@q4_k_mModel
3. Local reasoning，No network connection required
4. Need to predown the model
Deployment steps：
1. InstallLM Studio
2. Download models from the community
3. Make sure the service runs onhttp://localhost:1234/v1' WHERE `id` = 'LLM_LMStudioLLM';

-- FastGPT configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://cloud.tryfastgpt.ai/account/apikey',
`remark` = 'FastGPTconfiguration description：
1. UseFastGPTPlatform services
2. Network connection required
3. From ProfilepromptInvalid，Yes.FastGPTConsole Settings
4. Support custom variables
Application steps：
1. Visits https://cloud.tryfastgpt.ai/account/apikey
2. AccessAPI key
3. Fill in configuration file' WHERE `id` = 'LLM_FastgptLLM';

-- Xinference configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/xorbitsai/inference',
`remark` = 'Xinferenceconfiguration description：
1. Locally deployedXinferenceServices
2. Current Configuration Useqwen2.5:72b-AWQModel
3. Local reasoning，No network connection required
4. Need to pre-start matching models
Deployment steps：
1. InstallXinference
2. Start service and load model
3. Make sure the service runs onhttp://localhost:9997' WHERE `id` = 'LLM_XinferenceLLM';

-- Xinference small-model configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/xorbitsai/inference',
`remark` = 'XinferenceSmall model configuration description：
1. Locally deployedXinferenceServices
2. Current Configuration Useqwen2.5:3b-AWQModel
3. Local reasoning，No network connection required
4. For Intentional Identification
Deployment steps：
1. InstallXinference
2. Start service and load model
3. Make sure the service runs onhttp://localhost:9997' WHERE `id` = 'LLM_XinferenceSmallLLM';

-- Volcengine edge-model gateway LLM configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://console.volcengine.com/vei/aigateway/',
`remark` = 'Large Model Gateway for Volcengine Engine EdgeLLMconfiguration description：
1. Use of large model gateways on the edges of volcanic engines
2. Need gateway access keys
3. Network connection required
4. Supportfunction_callFunctions
Application steps：
1. Visits https://console.volcengine.com/vei/aigateway/
2. Create gateway access key，Search and Check Doubao-pro-32k-functioncall
3. If you need to use voice synthesis，Check Together Doubao-Text-to-speech
4. Visits https://console.volcengine.com/vei/aigateway/tokens-list Get Keys
5. Fill in configuration file' WHERE `id` = 'LLM_VolcesAiGatewayLLM';

-- Update the memory model configuration descriptions.
-- No-memory configuration description.
UPDATE `ai_model_config` SET
`doc_link` = NULL,
`remark` = 'No Memory Configuration Description：
1. Do Not Save Dialogue History
2. Every conversation is independent.
3. No additional configuration required
4. It's a very private setting.' WHERE `id` = 'Memory_nomem';

-- Local short-term memory configuration description.
UPDATE `ai_model_config` SET
`doc_link` = NULL,
`remark` = 'Local short-term memory configuration description：
1. Use local storage to save conversation history
2. Pass.selected_moduleYes.llmWrap-up dialogue
3. Data saved locally，No upload to server
4. A context for privacy.
5. No additional configuration required' WHERE `id` = 'Memory_mem_local_short';

-- Mem0AI memory configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://app.mem0.ai/dashboard/api-keys',
`remark` = 'Mem0AIMemory Configuration Description：
1. UseMem0AIService Save Dialogue History
2. Yes.API key
3. Network connection required
4. Every month.1000Free call times
Application steps：
1. Visits https://app.mem0.ai/dashboard/api-keys
2. AccessAPI key
3. Fill in configuration file' WHERE `id` = 'Memory_mem0ai';

-- Update the intent model configuration descriptions.
-- No-intent-recognition configuration description.
UPDATE `ai_model_config` SET
`doc_link` = NULL,
`remark` = 'No Intentional Identification Configuration Description：
1. No intent recognition.
2. All conversations directly toLLMProcess
3. No additional configuration required
4. Fits to a simple conversation scene' WHERE `id` = 'Intent_nointent';

-- LLM intent-recognition configuration description.
UPDATE `ai_model_config` SET
`doc_link` = NULL,
`remark` = 'LLMIntentional Identification Profile：
1. Use independentLLMIntentional identification.
2. Default Useselected_module.LLMModels
3. You can configure the use of independentLLM（Like free.ChatGLMLLM）
4. Universality，But it increases processing time.
5. Control volume size etc. not supportediotOperation
configuration description：
1. Yes.llmfieldLLMModel
2. If not specified，Useselected_module.LLMModels' WHERE `id` = 'Intent_intent_llm';

-- Function-calling intent-recognition configuration description.
UPDATE `ai_model_config` SET
`doc_link` = NULL,
`remark` = 'Function Call Intent Identification Configuration Description：
1. UseLLMYes.function_callIt's a function of intent.
2. Needs selectedLLMSupportfunction_call
3. Call on demand，Let's go.
4. Support AlliotCommand
5. Default has loaded the following features：
   - handle_exit_intent（Exit Identification）
   - play_music（Music playing）
   - change_role（Role Switch）
   - get_weather（emotions）
   - get_news（News queries）
configuration description：
1. Yes.functionsField Configuration Functional Modules to Load
2. System default loaded base functionality，No duplicate configuration required
3. You can add custom functionality modules' WHERE `id` = 'Intent_function_call';

-- Update the VAD model configuration descriptions.
-- SileroVAD configuration description.
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/snakers4/silero-vad',
`remark` = 'SileroVADconfiguration description：
1. UseSileroVADModel for voice activity.
2. Local reasoning，No network connection required
3. Store it undermodels/snakers4_silero-vadContents
4. Configure Parameters：
   - threshold: 0.5（Voice detection threshold）
   - min_silence_duration_ms: 700（Minimal Mute Duration，milliseconds）
5. It'll take longer to stop talking.，It can be increased appropriately.min_silence_duration_msValue' WHERE `id` = 'VAD_SileroVAD';
