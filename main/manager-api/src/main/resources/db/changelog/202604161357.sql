-- Update Model Name：qwen2.5-vl-3b-instruct For qwen3.5-flash
UPDATE `ai_model_config` 
SET `config_json` = JSON_SET(`config_json`, '$.model_name', 'qwen3.5-flash')
WHERE `id` = 'VLLM_QwenVLVLLM' 
AND JSON_EXTRACT(`config_json`, '$.model_name') = 'qwen2.5-vl-3b-instruct';

-- Update Model Name：qwen-turbo For qwen-flash
UPDATE `ai_model_config` 
SET `config_json` = JSON_SET(`config_json`, '$.model_name', 'qwen-flash')
WHERE `id` = 'LLM_AliLLM' 
AND JSON_EXTRACT(`config_json`, '$.model_name') = 'qwen-turbo';

-- Update Remarks：qwen-turbo For qwen-flash
UPDATE `ai_model_config` 
SET `remark` = REPLACE(`remark`, 'qwen-turbo', 'qwen-flash')
WHERE `id` = 'LLM_AliLLM' 
AND `remark` LIKE '%qwen-turbo%';
