package xiaozhi.modules.agent.service;

import java.util.List;

import com.baomidou.mybatisplus.extension.repository.IRepository;

import xiaozhi.modules.agent.entity.AgentPluginMapping;

/**
 * @description For Table[ai_agent_plugin_mapping(AgentOnly map with plugin)]Database OperationsService
 * @createDate 2025-05-25 22:33:17
 */
public interface AgentPluginMappingService extends IRepository<AgentPluginMapping> {

    /**
     * By Smart BodyidFetch Plugin Parameters
     *
     * @param agentId
     * @return
     */
    List<AgentPluginMapping> agentPluginParamsByAgentId(String agentId);

    /**
     * By Smart BodyidRemove Plugin Parameters
     *
     * @param agentId
     */
    void deleteByAgentId(String agentId);

    /**
     * Based on PluginIDRemove Plugin Map for All Smarts
     *
     * @param pluginId PluginID
     */
    void deleteByPluginId(String pluginId);
}
