package xiaozhi.modules.agent.service;

import xiaozhi.common.service.BaseService;
import xiaozhi.modules.agent.entity.AgentContextProviderEntity;

public interface AgentContextProviderService extends BaseService<AgentContextProviderEntity> {
    /**
     * By Smart BodyIDGet Context Source Configuration
     * @param agentId SmartID
     * @return Context Source Configuration Entity
     */
    AgentContextProviderEntity getByAgentId(String agentId);

    /**
     * Save or update context source configuration
     * @param entity Entities
     */
    void saveOrUpdateByAgentId(AgentContextProviderEntity entity);

    /**
     * By Smart BodyIDDelete Context Source Configuration
     * @param agentId SmartID
     */
    void deleteByAgentId(String agentId);
}
