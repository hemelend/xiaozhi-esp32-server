package xiaozhi.modules.agent.entity;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@TableName(value = "ai_agent", autoResultMap = true)
@Schema(description = "智能体信息")
public class AgentEntity {

    @TableId(type = IdType.ASSIGN_UUID)
    @Schema(description = "AgentUnique identifier")
    private String id;

    @Schema(description = "Belongs toUser ID")
    private Long userId;

    @Schema(description = "AgentCode")
    private String agentCode;

    @Schema(description = "Agentname")
    private String agentName;

    @Schema(description = "Speech recognition model identifier")
    private String asrModelId;

    @Schema(description = "Voice activity detection identifier")
    private String vadModelId;

    @Schema(description = "Large language model identifier")
    private String llmModelId;

    @Schema(description = "Small model identifier")
    private String slmModelId;

    @Schema(description = "VLLMModelIdentifier")
    private String vllmModelId;

    @Schema(description = "Speech synthesisModelIdentifier")
    private String ttsModelId;

    @Schema(description = "VoiceIdentifier")
    private String ttsVoiceId;

    @Schema(description = "VoiceLanguage")
    private String ttsLanguage;

    @Schema(description = "TTS volume")
    private Integer ttsVolume;

    @Schema(description = "TTS speech speed")
    private Integer ttsRate;

    @Schema(description = "TTS pitch")
    private Integer ttsPitch;

    @Schema(description = "MemoryModelIdentifier")
    private String memModelId;

    @Schema(description = "Intent model identifier")
    private String intentModelId;

    @Schema(description = "Chat history configuration (0: no record, 1: text only, 2: text and audio)")
    private Integer chatHistoryConf;

    @Schema(description = "Role configuration parameters")
    private String systemPrompt;

    @Schema(description = "Summary memory", example = "Build an extensible dynamic memory network that preserves key information within limited space while intelligently maintaining the evolution  information\n" +
            "Summarize important user information from chat history to provide more personalized service in future conversations", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String summaryMemory;

    @Schema(description = "LanguageCode")
    private String langCode;

    @Schema(description = "Interaction language")
    private String language;

    @Schema(description = "MCP接入点禁用的原始工具名列表")
    @TableField(value = "mcp_endpoint_disabled_tools", typeHandler = JacksonTypeHandler.class)
    private List<String> mcpEndpointDisabledTools;

    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.ALWAYS)
    @Schema(description = "各共享MCP服务禁用的原始工具名")
    @TableField(value = "mcp_server_disabled_tools", typeHandler = JacksonTypeHandler.class)
    private Map<String, List<String>> mcpServerDisabledTools;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "Created by")
    private Long creator;

    @Schema(description = "Created at")
    private Date createdAt;

    @Schema(description = "Updated by")
    private Long updater;

    @Schema(description = "Updated at")
    private Date updatedAt;
}
