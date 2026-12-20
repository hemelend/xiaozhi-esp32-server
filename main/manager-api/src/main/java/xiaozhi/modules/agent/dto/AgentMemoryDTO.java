package xiaozhi.modules.agent.dto;

import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Smart body memory updateDTO
 */
@Data
@Schema(description = "AgentMemoryUpdateobject")
public class AgentMemoryDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "Summary memory", example = "Build an extensible dynamic memory network that preserves key information within limited space while intelligently maintaining the evolution  information\n" +
            "Summarize important user information from chat history to provide more personalized service in future conversations", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String summaryMemory;
}
