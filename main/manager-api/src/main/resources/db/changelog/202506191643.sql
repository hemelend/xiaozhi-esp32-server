-- LLMIntentional Identification Profile
UPDATE `ai_model_config` SET
`doc_link` = NULL,
`remark` = 'LLMIntentional Identification Profile：
1. Use independentLLMIntentional identification.
2. Default Useselected_module.LLMModels
3. You can configure the use of independentLLM（Like free.ChatGLMLLM）
4. Universality，But it increases processing time.
configuration description：
1. Yes.llmfieldLLMModel
2. If not specified，Useselected_module.LLMModels' WHERE `id` = 'Intent_intent_llm';

-- Function Call Intent Identification Configuration Description
UPDATE `ai_model_config` SET
`doc_link` = NULL,
`remark` = 'Function Call Intent Identification Configuration Description：
1. UseLLMYes.function_callIt's a function of intent.
2. Needs selectedLLMSupportfunction_call
3. Call on demand，Let's go.' WHERE `id` = 'Intent_function_call';
