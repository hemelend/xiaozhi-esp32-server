package xiaozhi.modules.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import xiaozhi.modules.agent.dto.ContextProviderDTO;
import xiaozhi.modules.agent.entity.AgentEntity;
import xiaozhi.modules.agent.entity.AgentPluginMapping;

import java.util.List;

/**
 * AgentMessage ReturnerVO
 * Right here.extendYeah.AgentEntity categoryAgentEntity,Follow-up needs to regulate return fieldscopyField Out
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AgentInfoVO extends AgentEntity
{
    @Schema(description = "PluginlistId")
    private List<AgentPluginMapping> functions;

    @Schema(description = "context sourceConfiguration")
    private List<ContextProviderDTO> contextProviders;

    @Schema(description = "Replacement wordsFileID list")
    private List<String> correctWordFileIds;

    @Schema(description = "CurrentConfigurationVersion")
    private Integer currentVersionNo;
}
