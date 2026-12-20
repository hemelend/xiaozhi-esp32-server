-- Update model supply table
UPDATE `ai_model_provider` SET fields = '[{"key": "host", "type": "string", "label": "Service Address"}, {"key": "port", "type": "number", "label": "PortNo. No."}, {"key": "type", "type": "string", "label": "ServiceType"}, {"key": "is_ssl", "type": "boolean", "label": "WhetherUseSSL"}, {"key": "api_key", "type": "string", "label": "API key"}, {"key": "output_dir", "type": "string", "label": "Output directory"}]' WHERE id = 'SYSTEM_ASR_FunASRServer';

-- Update Model Profile
UPDATE `ai_model_config` SET
config_json = '{"host": "127.0.0.1", "port": 10096, "type": "fun_server", "is_ssl": true, "api_key": "none", "output_dir": "tmp/"}',
`doc_link` = 'https://github.com/modelscope/FunASR/blob/main/runtime/docs/SDK_advanced_guide_online_zh.md',
`remark` = 'Independent deploymentFunASR，UseFunASRYes.APIServices，Just five words.
First sentence：mkdir -p ./funasr-runtime-resources/models
Second sentence：sudo docker run -p 10096:10095 -it --privileged=true -v $PWD/funasr-runtime-resources/models:/workspace/models registry.cn-hangzhou.aliyuncs.com/funasr_repo/funasr:funasr-runtime-sdk-online-cpu-0.1.12
The last sentence will enter the container.，Continue the third sentence.：cd FunASR/runtime
Do not quit the container，Continue the fourth sentence in the container：nohup bash run_server_2pass.sh --download-model-dir /workspace/models --vad-dir damo/speech_fsmn_vad_zh-cn-16k-common-onnx --model-dir damo/speech_paraformer-large-vad-punc_asr_nat-zh-cn-16k-common-vocab8404-onnx  --online-model-dir damo/speech_paraformer-large_asr_nat-zh-cn-16k-common-vocab8404-online-onnx  --punc-dir damo/punc_ct-transformer_zh-cn-common-vad_realtime-vocab272727-onnx --lm-dir damo/speech_ngram_lm_zh-cn-ai-wesp-fst --itn-dir thuduj12/fst_itn_zh --hotword /workspace/models/hotwords.txt > log.txt 2>&1 &
The last sentence will enter the container.，Continue the fifth sentence.：tail -f log.txt
After the implementation of the fifth sentence，You'll see the model download log.，You can connect after download.
Use aboveCPUInference，If there is.GPU，Detailed references：https://github.com/modelscope/FunASR/blob/main/runtime/docs/SDK_advanced_guide_online_zh.md' WHERE `id` = 'ASR_FunASRServer';

-- FishSpeechconfiguration description
UPDATE `ai_model_config` SET
`doc_link` = 'https://github.com/xinnan-tech/xiaozhi-esp32-server/blob/main/docs/fish-speech-integration.md',
`remark` = 'FishSpeechconfiguration description：
1. Local deployment requiredFishSpeechServices
2. Support custom sound
3. Local reasoning，No network connection required
4. Save Output File Intmp/Contents
5. Reference Curriculumhttps://github.com/xinnan-tech/xiaozhi-esp32-server/blob/main/docs/fish-speech-integration.md' WHERE `id` = 'TTS_FishSpeech';
