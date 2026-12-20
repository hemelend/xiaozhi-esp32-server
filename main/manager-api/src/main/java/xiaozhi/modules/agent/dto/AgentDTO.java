package xiaozhi.modules.agent.dto;

import java.util.Date;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import xiaozhi.modules.agent.dto.AgentTagDTO;

/**
 * Smart Data Transfer Object
 * To transfer intelligence-related data between service and control layers
 */
@Data
@Schema(description = "Agentobject")
public class AgentDTO {
    @Schema(description = "AgentCode", example = "AGT_1234567890")
    private String id;

    @Schema(description = "Agentname", example = "Customer Support Assistant")
    private String agentName;

    @Schema(description = "Speech synthesisModel name", example = "tts_model_01")
    private String ttsModelName;

    @Schema(description = "Voice name", example = "voice_01")
    private String ttsVoiceName;

    @Schema(description = "Large language model name", example = "llm_model_01")
    private String llmModelName;

    @Schema(description = "VisionModel name", example = "vllm_model_01")
    private String vllmModelName;

    @Schema(description = "MemoryModelID", example = "mem_model_01")
    private String memModelId;

    @Schema(description = "Role configuration parameters", example = "You are a pressional customer support assistant responsible for answering user questions and providing help")
    private String systemPrompt;

    @Schema(description = "Summary memory", example = "Build an extensible dynamic memory network that preserves key information within limited space while intelligently maintaining the evolution  information\n" +
            "Summarize important user information from chat history to provide more personalized service in future conversations", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String summaryMemory;

    @Schema(description = "Last connection time", example = "2024-03-20 10:00:00")
    private Date lastConnectedAt;

    @Schema(description = "Devicecount", example = "10")
    private Integer deviceCount;

    @Schema(description = "Taglist")
    private List<AgentTagDTO> tags;
}
