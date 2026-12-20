-- VLLMModel provider
delete from `ai_model_provider` where id = 'SYSTEM_VLLM_openai';
INSERT INTO `ai_model_provider` (`id`, `model_type`, `provider_code`, `name`, `fields`, `sort`, `creator`, `create_date`, `updater`, `update_date`) VALUES
('SYSTEM_VLLM_openai', 'VLLM', 'openai', 'OpenAIAPI', '[{"key":"base_url","label":"Base URL","type":"string"},{"key":"model_name","label":"Model name","type":"string"},{"key":"api_key","label":"API key","type":"string"}]', 9, 1, NOW(), 1, NOW());

-- VLLMModel Configuration
delete from `ai_model_config` where id = 'VLLM_ChatGLMVLLM';
INSERT INTO `ai_model_config` VALUES ('VLLM_ChatGLMVLLM', 'VLLM', 'ChatGLMVLLM', 'Intellectual visionAI', 1, 1, '{\"type\": \"openai\", \"model_name\": \"glm-4v-flash\", \"base_url\": \"https://open.bigmodel.cn/api/paas/v4/\", \"api_key\": \"Yours.api_key\"}', NULL, NULL, 1, NULL, NULL, NULL, NULL);

-- Update Document
UPDATE `ai_model_config` SET
`doc_link` = 'https://bigmodel.cn/usercenter/proj-mgmt/apikeys',
`remark` = 'Intellectual visionAIconfiguration description：
1. Visits https://bigmodel.cn/usercenter/proj-mgmt/apikeys
2. Register and AccessAPI key
3. Fill in configuration file' WHERE `id` = 'VLLM_ChatGLMVLLM';


-- Add Parameters
INSERT INTO `sys_params` (id, param_code, param_value, value_type, param_type, remark) VALUES (113, 'server.http_port', '8003', 'number', 1, 'httpServiceYes.Port，To start visual analysisAPI');
INSERT INTO `sys_params` (id, param_code, param_value, value_type, param_type, remark) VALUES (114, 'server.vision_explain', 'null', 'string', 1, 'Visual analysisAPI address，To Send ToDevice，Multiple uses;Separate');

-- Agent AddVLLMModel Configuration
ALTER TABLE `ai_agent`
ADD COLUMN `vllm_model_id` varchar(32) NULL DEFAULT 'VLLM_ChatGLMVLLM' COMMENT 'VisualModelIdentifier' AFTER `llm_model_id`;

-- Add Agent TemplateVLLMModel Configuration
ALTER TABLE `ai_agent_template`
ADD COLUMN `vllm_model_id` varchar(32) NULL DEFAULT 'VLLM_ChatGLMVLLM' COMMENT 'VisualModelIdentifier' AFTER `llm_model_id`;
