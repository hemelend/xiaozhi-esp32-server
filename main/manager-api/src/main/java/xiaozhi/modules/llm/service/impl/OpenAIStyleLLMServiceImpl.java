package xiaozhi.modules.llm.service.impl;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import xiaozhi.modules.llm.service.LLMService;
import xiaozhi.modules.model.entity.ModelConfigEntity;
import xiaozhi.modules.model.service.ModelConfigService;

/**
 * OpenAIStyleAPIYes.LLMService realization
 * Support for Aliyun.,DeepSeek,ChatGLMCompatibilityOpenAI APIModels
 */
@Slf4j
@Service
public class OpenAIStyleLLMServiceImpl implements LLMService {

    // Platform domain name and its parameters need to be disabled
    private static final Map<String, Map<String, Object>> THINKING_DISABLED_DOMAINS = new LinkedHashMap<>();
    static {
        THINKING_DISABLED_DOMAINS.put("aliyuncs.com", Map.of("enable_thinking", false));
        Map<String, Object> thinkingDisabled = Map.of("thinking", Map.of("type", "disabled"));
        THINKING_DISABLED_DOMAINS.put("deepseek.com", thinkingDisabled);
        THINKING_DISABLED_DOMAINS.put("bigmodel.cn", thinkingDisabled);
        THINKING_DISABLED_DOMAINS.put("moonshot.cn", thinkingDisabled);
        THINKING_DISABLED_DOMAINS.put("volces.com", thinkingDisabled);
    }

    @Autowired
    private ModelConfigService modelConfigService;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Auto Disable Thinking Mode by Domain Name
     */
    private void applyThinkingDisabled(String baseUrl, Map<String, Object> requestBody) {
        for (Map.Entry<String, Map<String, Object>> entry : THINKING_DISABLED_DOMAINS.entrySet()) {
            if (baseUrl.contains(entry.getKey())) {
                requestBody.putAll(entry.getValue());
                log.info(" as Domain Name {} disabledThink.modeparameters: {}", baseUrl, entry.getValue());
                break;
            }
        }
    }

    private static final String DEFAULT_SUMMARY_PROMPT = "You.YesAn experienced one.  MemorySummaryHe's good at it.ConversationContentConductSummarySummaryFollowrule\n1,SummaryUser  ImportantInformationYes.NotCome on.  ConversationIt provides for more personalization  Service\n2,NottoDuplicateSummaryNottoBefore I forget.MemoryUnless it was.  MemoryOver.1800WordNoitNottoForget it.,NottoCompressionUser  historyMemory\n3,UserControl  Devicevolume,PlaybackMusic,DayGas,Logout,NotYes.Conversationetc. and UserIn itselfNone  ContentThese.InformationNotRequiredAdd toSummaryMedium\n4,ChatContentMedium  TodayDay  DateTime,TodayDay  DayGas and UserEventsNone  DataThese.Informationsuch asI'll take it.MemoryStorage affects follow-up.ConversationThese.InformationNotRequiredAdd toSummaryMedium\n5,NottoPutDeviceControl  OutcomeResult and FailedResultAdd toSummaryChinaNottoPutUser  Some bullshit added.SummaryMedium\n6,Notto as Yeah.SummaryAnd...Summarysuch asGo.User  ChatNoMeaningPleaseBackendI see.  historyRecordYeah.YesCanHere.  \n7,onlyRequiredBackendSummarySummaryIt's strictly under control.1800Word\n8,NottocontainsCode,xmlNotRequiredExplanation,Comment and DescriptionSaveMemoryTimeonlyfromConversationRippingInformationNottoIntegration ExampleContent\n9,such asThe fruit is delivered.historyMemoryPleaseWillNewConversationContent and historyMemoryConvergence retentionHasValue  historyInformationwhileAddNew  ImportantInformation\n\nhistoryMemory\n{history_memory}\n\nNewConversationContent\n{conversation}";

    private static final String DEFAULT_TITLE_PROMPT = "PleaseByBelowConversationContentGenerate a simple  SessionTitle(About15In)onlyBackendTitleNottocontainsAny explanation. or Punctuation\n{conversation}";

    /**
     * Ollama的OpenAI兼容端点位于{base_url}/v1下，与xiaozhi-server侧ollama provider逻辑保持一致：
     * 先去尾斜杠、再剥离用户误填的完整端点后缀，仅对不含路径的纯主机地址补/v1。
     * 空串返回null，交由上层"配置不完整"必填校验拦截
     */
    private static String normalizeOllamaBaseUrl(String baseUrl) {
        if (baseUrl == null) {
            return null;
        }
        String url = baseUrl.trim();
        if (url.isEmpty()) {
            return null;
        }
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (url.endsWith("/chat/completions")) {
            url = url.substring(0, url.length() - "/chat/completions".length());
            while (url.endsWith("/")) {
                url = url.substring(0, url.length() - 1);
            }
        }
        if (url.isEmpty()) {
            return null;
        }
        if (url.replaceFirst("^https?://[^/]+", "").isEmpty()) {
            url = url + "/v1";
        }
        return url;
    }

    @Override
    public String generateSummary(String conversation) {
        return generateSummary(conversation, null, null);
    }

    @Override
    public String generateSummaryWithModel(String conversation, String modelId) {
        return generateSummary(conversation, null, modelId);
    }

    @Override
    public String generateSummary(String conversation, String promptTemplate, String modelId) {
        if (!isAvailable()) {
            log.warn("LLMServiceNotCanuseCannotGenerateSummary");
            return "LLMServiceNotCanuseCannotGenerateSummary";
        }

        try {
            // Get from the smart consoleLLMModel Configuration
            ModelConfigEntity llmConfig;
            if (modelId != null && !modelId.trim().isEmpty()) {
                // Through specific modelsIDFetch Configuration
                llmConfig = modelConfigService.getModelByIdFromCache(modelId);
            } else {
                // Keep Backward Compatibility,Use default configuration
                llmConfig = getDefaultLLMConfig();
            }

            if (llmConfig == null || llmConfig.getConfigJson() == null) {
                log.error("Not foundCanuse  LLMModel configurationmodelId: {}", modelId);
                return "Not foundCanuse  LLMModel configuration";
            }

            JSONObject configJson = llmConfig.getConfigJson();
            String baseUrl = configJson.getStr("base_url");
            String model = configJson.getStr("model_name");
            String apiKey = configJson.getStr("api_key");
            if ("ollama".equalsIgnoreCase(configJson.getStr("type"))) {
                baseUrl = normalizeOllamaBaseUrl(baseUrl);
                // Ollama免鉴权：未填api_key时兜底为"ollama"，与xiaozhi-server侧ollama.py一致
                if (StringUtils.isBlank(apiKey)) {
                    apiKey = "ollama";
                }
            }
            Double temperature = configJson.getDouble("temperature");
            Integer maxTokens = configJson.getInt("max_tokens");

            if (StringUtils.isBlank(baseUrl) || StringUtils.isBlank(apiKey)) {
                log.error("LLMConfigurationNotFullbaseUrl or apikeyis empty");
                return "LLMConfigurationNotFullCannotGenerateSummary";
            }

            // Build hints
            String prompt = (promptTemplate != null ? promptTemplate : DEFAULT_SUMMARY_PROMPT).replace("{conversation}",
                    conversation);

            // Build Request
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model != null ? model : "gpt-3.5-turbo");

            Map<String, Object> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", prompt);

            requestBody.put("messages", List.of(message));
            requestBody.put("temperature", temperature != null ? temperature : 0.7);
            requestBody.put("max_tokens", maxTokens != null ? maxTokens : 2000);

            // Disable think mode
            applyThinkingDisabled(baseUrl, requestBody);

            // SendHTTPRequest
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Build FullAPI URL
            String apiUrl = baseUrl;
            if (!apiUrl.endsWith("/chat/completions")) {
                if (!apiUrl.endsWith("/")) {
                    apiUrl += "/";
                }
                apiUrl += "chat/completions";
            }

            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                JSONObject responseJson = JSONUtil.parseObj(response.getBody());
                JSONArray choices = responseJson.getJSONArray("choices");
                if (choices != null && choices.size() > 0) {
                    JSONObject choice = choices.getJSONObject(0);
                    JSONObject messageObj = choice.getJSONObject("message");
                    return messageObj.getStr("content");
                }
            } else {
                log.error("LLM APITransferuseFailedStatusCode{}Response{}", response.getStatusCode(), response.getBody());
            }
        } catch (Exception e) {
            log.error("TransferuseLLMServiceGenerateSummaryPeriodExceptionmodelId: {}", modelId, e);
        }

        return "GenerateSummaryFailedPleaseTry again later.";
    }

    @Override
    public String generateSummary(String conversation, String promptTemplate) {
        return generateSummary(conversation, promptTemplate, null);
    }

    @Override
    public String generateSummaryWithHistory(String conversation, String historyMemory, String promptTemplate,
            String modelId) {
        if (!isAvailable()) {
            log.warn("LLMServiceNotCanuseCannotGenerateSummary");
            return "LLMServiceNotCanuseCannotGenerateSummary";
        }

        try {
            // Get from the smart consoleLLMModel Configuration
            ModelConfigEntity llmConfig;
            if (modelId != null && !modelId.trim().isEmpty()) {
                llmConfig = modelConfigService.getModelByIdFromCache(modelId);
            } else {
                llmConfig = getDefaultLLMConfig();
            }

            if (llmConfig == null || llmConfig.getConfigJson() == null) {
                log.error("Not foundCanuse  LLMModel configurationmodelId: {}", modelId);
                return "Not foundCanuse  LLMModel configuration";
            }

            JSONObject configJson = llmConfig.getConfigJson();
            String baseUrl = configJson.getStr("base_url");
            String model = configJson.getStr("model_name");
            String apiKey = configJson.getStr("api_key");
            if ("ollama".equalsIgnoreCase(configJson.getStr("type"))) {
                baseUrl = normalizeOllamaBaseUrl(baseUrl);
                // Ollama免鉴权：未填api_key时兜底为"ollama"，与xiaozhi-server侧ollama.py一致
                if (StringUtils.isBlank(apiKey)) {
                    apiKey = "ollama";
                }
            }

            if (StringUtils.isBlank(baseUrl) || StringUtils.isBlank(apiKey)) {
                log.error("LLMConfigurationNotFullbaseUrl or apikeyis empty");
                return "LLMConfigurationNotFullCannotGenerateSummary";
            }

            // Build hints,Include historical memory
            String prompt = (promptTemplate != null ? promptTemplate : DEFAULT_SUMMARY_PROMPT)
                    .replace("{history_memory}", historyMemory != null ? historyMemory : "NonehistoryMemory")
                    .replace("{conversation}", conversation);

            // Build Request
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model != null ? model : "gpt-3.5-turbo");

            Map<String, Object> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", prompt);

            requestBody.put("messages", List.of(message));
            requestBody.put("temperature", 0.2);
            requestBody.put("max_tokens", 2000);

            // Disable think mode
            applyThinkingDisabled(baseUrl, requestBody);

            // SendHTTPRequest
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Build FullAPI URL
            String apiUrl = baseUrl;
            if (!apiUrl.endsWith("/chat/completions")) {
                if (!apiUrl.endsWith("/")) {
                    apiUrl += "/";
                }
                apiUrl += "chat/completions";
            }

            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                JSONObject responseJson = JSONUtil.parseObj(response.getBody());
                JSONArray choices = responseJson.getJSONArray("choices");
                if (choices != null && choices.size() > 0) {
                    JSONObject choice = choices.getJSONObject(0);
                    JSONObject messageObj = choice.getJSONObject("message");
                    return messageObj.getStr("content");
                }
            } else {
                log.error("LLM APITransferuseFailedStatusCode{}Response{}", response.getStatusCode(), response.getBody());
            }
        } catch (Exception e) {
            log.error("TransferuseLLMServiceGenerateSummaryPeriodExceptionmodelId: {}", modelId, e);
        }

        return "GenerateSummaryFailedPleaseTry again later.";
    }

    @Override
    public boolean isAvailable() {
        try {
            ModelConfigEntity defaultLLMConfig = getDefaultLLMConfig();
            if (defaultLLMConfig == null || defaultLLMConfig.getConfigJson() == null) {
                return false;
            }

            JSONObject configJson = defaultLLMConfig.getConfigJson();
            String baseUrl = configJson.getStr("base_url");
            String apiKey = configJson.getStr("api_keyword");

            // Ollama免鉴权：不要求api_key
            boolean ollama = "ollama".equalsIgnoreCase(configJson.getStr("type"));
            return baseUrl != null && !baseUrl.trim().isEmpty() &&
                    (ollama || (apiKey != null && !apiKey.trim().isEmpty()));
        } catch (Exception e) {
            log.error("InspectionLLMServiceCanuseSex happens.Exception", e);
            return false;
        }
    }

    @Override
    public boolean isAvailable(String modelId) {
        try {
            if (modelId == null || modelId.trim().isEmpty()) {
                return isAvailable();
            }

            // Through specific modelsIDFetch Configuration
            ModelConfigEntity modelConfig = modelConfigService.getModelByIdFromCache(modelId);
            if (modelConfig == null || modelConfig.getConfigJson() == null) {
                log.warn("Not foundspecify  LLMModel configurationmodelId: {}", modelId);
                return false;
            }

            JSONObject configJson = modelConfig.getConfigJson();
            String baseUrl = configJson.getStr("base_url");
            String apiKey = configJson.getStr("api_keyword");

            // Ollama免鉴权：不要求api_key
            boolean ollama = "ollama".equalsIgnoreCase(configJson.getStr("type"));
            return baseUrl != null && !baseUrl.trim().isEmpty() &&
                    (ollama || (apiKey != null && !apiKey.trim().isEmpty()));
        } catch (Exception e) {
            log.error("InspectionLLMServiceCanuseSex happens.ExceptionmodelId: {}", modelId, e);
            return false;
        }
    }

    /**
     * Retrieving defaults from smart consoleLLMModel Configuration
     */
    private ModelConfigEntity getDefaultLLMConfig() {
        try {
            // Get All EnabledLLMModel Configuration
            List<ModelConfigEntity> llmConfigs = modelConfigService.getEnabledModelsByType("LLM");
            if (llmConfigs == null || llmConfigs.isEmpty()) {
                return null;
            }

            // Prefer to default configuration,Return first enabled configuration if no default configuration
            for (ModelConfigEntity config : llmConfigs) {
                if (config.getIsDefault() != null && config.getIsDefault() == 1) {
                    return config;
                }
            }

            return llmConfigs.get(0);
        } catch (Exception e) {
            log.error("GetLLMModel configurationPeriodException", e);
            return null;
        }
    }

    @Override
    public String generateTitle(String conversation, String modelId) {
        if (!isAvailable()) {
            log.warn("LLMServiceNotCanuseCannotGenerateTitle");
            return null;
        }

        try {
            ModelConfigEntity llmConfig;
            if (modelId != null && !modelId.trim().isEmpty()) {
                llmConfig = modelConfigService.getModelByIdFromCache(modelId);
            } else {
                llmConfig = getDefaultLLMConfig();
            }

            if (llmConfig == null || llmConfig.getConfigJson() == null) {
                log.error("Not foundCanuse  LLMModel configurationmodelId: {}", modelId);
                return null;
            }

            JSONObject configJson = llmConfig.getConfigJson();
            String baseUrl = configJson.getStr("base_url");
            String model = configJson.getStr("model_name");
            String apiKey = configJson.getStr("api_key");
            if ("ollama".equalsIgnoreCase(configJson.getStr("type"))) {
                baseUrl = normalizeOllamaBaseUrl(baseUrl);
                // Ollama免鉴权：未填api_key时兜底为"ollama"，与xiaozhi-server侧ollama.py一致
                if (StringUtils.isBlank(apiKey)) {
                    apiKey = "ollama";
                }
            }

            if (StringUtils.isBlank(baseUrl) || StringUtils.isBlank(apiKey)) {
                log.error("LLMConfigurationNotFullbaseUrl or apikeyis empty");
                return null;
            }

            String prompt = DEFAULT_TITLE_PROMPT.replace("{conversation}", conversation);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model != null ? model : "gpt-3.5-turbo");

            Map<String, Object> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", prompt);

            requestBody.put("messages", List.of(message));
            requestBody.put("temperature", 0.3);
            requestBody.put("max_tokens", 50);

            // Disable think mode
            applyThinkingDisabled(baseUrl, requestBody);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            String apiUrl = baseUrl;
            if (!apiUrl.endsWith("/chat/completions")) {
                if (!apiUrl.endsWith("/")) {
                    apiUrl += "/";
                }
                apiUrl += "chat/completions";
            }

            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl, HttpMethod.POST, entity, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                JSONObject responseJson = JSONUtil.parseObj(response.getBody());
                JSONArray choices = responseJson.getJSONArray("choices");
                if (choices != null && choices.size() > 0) {
                    JSONObject choice = choices.getJSONObject(0);
                    JSONObject messageObj = choice.getJSONObject("message");
                    String title = messageObj.getStr("content");
                    if (StringUtils.isNotBlank(title)) {
                        title = title.trim().replaceAll("[.!?,;''\"\"[]()]", "");
                        if (title.length() > 15) {
                            title = title.substring(0, 15);
                        }
                        return title;
                    }
                }
            } else {
                log.error("LLM APITransferuseFailedStatusCode{}Response{}", response.getStatusCode(), response.getBody());
            }
        } catch (Exception e) {
            log.error("TransferuseLLMServiceGenerateTitlePeriodExceptionmodelId: {}", modelId, e);
        }

        return null;
    }
}
