delete from `ai_model_config` where id = 'LLM_XunfeiSparkLLM';
INSERT INTO `ai_model_config` VALUES ('LLM_XunfeiSparkLLM', 'LLM', 'The Intelligent Fire is aware of it.Model', 'The Intelligent Fire is aware of it.Model', 0, 1, '{"type": "openai", "model_name": "generalv3.5", "base_url": "https://spark-api-open.xf-yun.com/v1", "api_password": "Yours.api_password", "temperature": 0.5, "max_tokens": 2048, "top_p": 1.0, "frequency_penalty": 0.0}', 'https://www.xfyun.cn/doc/spark/HTTP%E8%B0%83%E7%94%A8%E6%96%87%E6%A1%A3.html', 'The Intelligent Fire is aware of it.Model，Support for multiple rounds of dialogue、TextGenerate Equivalence', 14, NULL, NULL, NULL, NULL);

-- Note document to update the Intelstar Fire Awareness Large Model configuration
UPDATE `ai_model_config` SET
`doc_link` = 'https://www.xfyun.cn/doc/spark/HTTP%E8%B0%83%E7%94%A8%E6%96%87%E6%A1%A3.html',
`remark` = 'Intelsight large model configuration：
1. Open platform for login https://www.xfyun.cn/，Each model corresponds to each.api_password,You need to see the corresponding model when you change the modelapi_password
2. Create a Big Fire Awareness Model Application AccessAPI Password
3. Parameter Description：
   - api_password: API Password，After creating an open platform application
   - model_name: Model Name，Supportgeneralv3.5、generalv3Version
   - base_url: APIAddress，Defaulthttps://spark-api-open.xf-yun.com/v1
   - temperature: Temperature parameters，Control to generate randomity，Scope0-1，Default0.5
   - max_tokens: Maximum outputtokenNumber，Default2048
   - top_p: Core sample parameters，Control the diversity of vocabulary，Default1.0
   - frequency_penalty: Frequency penalty，Lower duplicate content，Default0.0
4. Each model corresponds to each.api_password,You need to see the corresponding model when you change the modelapi_password。
' WHERE `id` = 'LLM_XunfeiSparkLLM';
