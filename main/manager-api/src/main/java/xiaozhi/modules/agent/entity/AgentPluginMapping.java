package xiaozhi.modules.agent.entity;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * AgentOnly map with plugin
 *
 * @TableName ai_agent_plugin_mapping
 */
@Data
@TableName(value = "ai_agent_plugin_mapping")
@Schema(description = "Agent and Plugin  UniqueMappingTable")
public class AgentPluginMapping implements Serializable {
    /**
     * Primary Key
     */
    @TableId(type = IdType.ASSIGN_ID)
    @Schema(description = "MappingInformationPrimary keywordID")
    private Long id;

    /**
     * SmartID
     */
    @Schema(description = "AgentID")
    private String agentId;

    /**
     * PluginID
     */
    @Schema(description = "PluginID")
    private String pluginId;

    /**
     * Plugin Parameter(Json)Format
     */
    @Schema(description = "Pluginparameters(Json)Format")
    private String paramInfo;

    // Redundancy Fields,For ease of referenceidWhen querying plugins,Checking out the plugin.Provider_code,For more details.daoLayerxmlDocumentation
    @TableField(exist = false)
    @Schema(description = "Pluginprovider_code, CorrespondingTableai_model_provider")
    private String providerCode;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
