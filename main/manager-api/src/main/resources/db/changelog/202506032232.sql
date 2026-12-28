-- VLLMModel Configuration
delete from `ai_model_config` where id = 'VLLM_QwenVLVLLM';
INSERT INTO `ai_model_config` VALUES ('VLLM_QwenVLVLLM', 'VLLM', 'QwenVLVLLM', 'See?Model', 0, 1, '{\"type\": \"openai\", \"model_name\": \"qwen2.5-vl-3b-instruct\", \"base_url\": \"https://dashscope.aliyuncs.com/compatible-mode/v1\", \"api_key\": \"Yours.api_key\"}', NULL, NULL, 2, NULL, NULL, NULL, NULL);

-- Update Document
UPDATE `ai_model_config` SET
`doc_link` = 'https://bailian.console.aliyun.com/?tab=api#/api/?type=model&url=https%3A%2F%2Fhelp.aliyun.com%2Fdocument_detail%2F2845564.html&renderType=iframe',
`remark` = 'Question visual model configuration：
1. Visits https://bailian.console.aliyun.com/?tab=model#/api-key
2. Register and AccessAPI key
3. Fill in configuration file' WHERE `id` = 'VLLM_QwenVLVLLM';

-- Delete Parameters，Both parameters have been moved topythonProfile
delete from `sys_params` where id  in (113,114);
