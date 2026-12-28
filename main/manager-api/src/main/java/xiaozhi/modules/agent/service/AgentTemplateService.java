package xiaozhi.modules.agent.service;

import com.baomidou.mybatisplus.extension.repository.IRepository;

import xiaozhi.modules.agent.entity.AgentTemplateEntity;

/**
 * @author chenerlei
 * @description For Table[ai_agent_template(Smart Body Configuration Template)]Database OperationsService
 * @createDate 2025-03-22 11:48:18
 */
public interface AgentTemplateService extends IRepository<AgentTemplateEntity> {

    /**
     * Get Default Templates
     *
     * @return Default Template Entity
     */
    AgentTemplateEntity getDefaultTemplate();

    /**
     * Update the model in the default templateID
     *
     * @param modelType Model Type
     * @param modelId   ModelID
     */
    void updateDefaultTemplateModelId(String modelType, String modelId);

    /**
     * Reorder the remaining template after deleting the template
     *
     * @param deletedSort Sort value of the deleted template
     */
    void reorderTemplatesAfterDelete(Integer deletedSort);

    /**
     * Get the next available sorting number(Search for the smallest unused serial number)
     *
     * @return Next available sorting number
     */
    Integer getNextAvailableSort();
}
