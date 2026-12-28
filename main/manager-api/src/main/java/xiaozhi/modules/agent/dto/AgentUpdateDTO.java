package xiaozhi.modules.agent.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import xiaozhi.common.utils.JsonUtils;

/**
 * Smart UpdateDTO
 * Specially used to update smart bodies,idFields are necessary,To identify the smart body to update
 * All other fields are not required,Update provided fields only
 */
@Data
@Schema(description = "AgentUpdateobject")
public class AgentUpdateDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "AgentCode", example = "AGT_1234567890", nullable = true)
    private String agentCode;

    @Schema(description = "Agentname", example = "Customer Support Assistant", nullable = true)
    private String agentName;

    @Schema(description = "Speech recognition model identifier", example = "asr_model_02", nullable = true)
    private String asrModelId;

    @Schema(description = "Voice activity detection identifier", example = "vad_model_02", nullable = true)
    private String vadModelId;

    @Schema(description = "Large language model identifier", example = "llm_model_02", nullable = true)
    private String llmModelId;

    @Schema(description = "Small language model identifier", example = "slm_model_02", nullable = true)
    private String slmModelId;

    @Schema(description = "VLLMModelIdentifier", example = "vllm_model_02", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String vllmModelId;

    @Schema(description = "Speech synthesisModelIdentifier", example = "tts_model_02", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String ttsModelId;

    @Schema(description = "VoiceIdentifier", example = "voice_02", nullable = true)
    private String ttsVoiceId;

    @Schema(description = "Voice language", example = "Mandarin", nullable = true)
    private String ttsLanguage;

    @Schema(description = "TTS volume", example = "50", nullable = true)
    private Integer ttsVolume;

    @Schema(description = "TTS speech speed", example = "50", nullable = true)
    private Integer ttsRate;

    @Schema(description = "TTS pitch", example = "50", nullable = true)
    private Integer ttsPitch;

    @Schema(description = "MemoryModelIdentifier", example = "mem_model_02", nullable = true)
    private String memModelId;

    @Schema(description = "Intent model identifier", example = "intent_model_02", nullable = true)
    private String intentModelId;

    @Schema(description = "Plugin function information", nullable = true)
    private List<FunctionInfo> functions;

    @Schema(description = "Role configuration parameters", example = "You are a pressional customer support assistant responsible for answering user questions and providing help", nullable = true)
    private String systemPrompt;

    @Schema(description = "Summary memory", example = "Build an extensible dynamic memory network that preserves key information within limited space while intelligently maintaining the evolution  information\n"
            + "Summarize important user information from chat history to provide more personalized service in future conversations", nullable = true)
    private String summaryMemory;

    @Schema(description = "Chat history configuration (0: no record, 1: text only, 2: text and audio)", example = "3", nullable = true)
    private Integer chatHistoryConf;

    @Schema(description = "LanguageCode", example = "zh_CN", nullable = true)
    private String langCode;

    @Schema(description = "Interaction language", example = "zh_CN", nullable = true)
    private String language;

    @Schema(description = "MCP接入点禁用的原始工具名列表；缺省不修改，空数组清除全部禁用", nullable = true)
    private List<String> mcpEndpointDisabledTools;

    @Schema(description = "各共享MCP服务禁用的工具；缺省不修改，空对象清除")
    private Map<String, List<String>> mcpServerDisabledTools;

    public void setMcpServerDisabledTools(Map<String, ?> value) {
        mcpServerDisabledTools = SharedMcpDisabledTools.normalize(value);
    }

    @Schema(description = "排序", example = "1", nullable = true)
    private Integer sort;

    @Schema(description = "Context source configuration", nullable = true)
    private List<ContextProviderDTO> contextProviders;

    @Schema(description = "Replacement wordsFileID list", nullable = true)
    private List<String> correctWordFileIds;

    @Schema(description = "Tag namelist", nullable = true)
    private List<String> tagNames;

    @Schema(description = "TagID list", nullable = true)
    private List<String> tagIds;

    @Data
    @Schema(description = "PluginfunctionInformation")
    public static class FunctionInfo implements Serializable {
        private static final TypeReference<HashMap<String, Object>> PARAM_INFO_TYPE = new TypeReference<>() {
        };

        @Schema(description = "PluginID", example = "plugin_01")
        private String pluginId;

        @Schema(description = "functionparametersInformation", nullable = true)
        private HashMap<String, Object> paramInfo = new HashMap<>();

        public void setParamInfo(Object paramInfo) {
            this.paramInfo = normalizeParamInfo(paramInfo);
        }

        private static HashMap<String, Object> normalizeParamInfo(Object paramInfo) {
            if (paramInfo == null) {
                return new HashMap<>();
            }
            if (paramInfo instanceof String value) {
                if (value.trim().isEmpty()) {
                    return new HashMap<>();
                }
                return JsonUtils.parseObject(value, PARAM_INFO_TYPE);
            }
            if (paramInfo instanceof Map<?, ?> value) {
                HashMap<String, Object> normalized = new HashMap<>();
                value.forEach((key, val) -> {
                    if (key != null) {
                        normalized.put(String.valueOf(key), val);
                    }
                });
                return normalized;
            }
            return JsonUtils.parseObject(JsonUtils.toJsonString(paramInfo), PARAM_INFO_TYPE);
        }

        private static final long serialVersionUID = 1L;
    }
}
