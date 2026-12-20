package xiaozhi.modules.knowledge.service;

import java.util.List;
import java.util.Map;

import xiaozhi.common.page.PageData;
import xiaozhi.common.service.BaseService;
import xiaozhi.modules.knowledge.dto.KnowledgeBaseDTO;
import xiaozhi.modules.knowledge.entity.KnowledgeBaseEntity;
import xiaozhi.modules.model.entity.ModelConfigEntity;

/**
 * Knowledge-base service interface.
 */
public interface KnowledgeBaseService extends BaseService<KnowledgeBaseEntity> {

    /**
     * Get a paginated list of knowledge bases.
     *
     * @param knowledgeBaseDTO Search criteria.
     * @param page             Page number.
     * @param limit            Number of items per page.
     * @return Paginated data.
     */
    PageData<KnowledgeBaseDTO> getPageList(KnowledgeBaseDTO knowledgeBaseDTO, Integer page, Integer limit);

    /**
     * Get knowledge-base details by ID.
     *
     * @param id Knowledge-base ID.
     * @return Knowledge-base details.
     */
    KnowledgeBaseDTO getById(String id);

    /**
     * Create a knowledge base.
     *
     * @param knowledgeBaseDTO Knowledge-base information.
     * @return The created knowledge base.
     */
    KnowledgeBaseDTO save(KnowledgeBaseDTO knowledgeBaseDTO);

    /**
     * Update a knowledge base.
     *
     * @param knowledgeBaseDTO Knowledge-base information.
     * @return The updated knowledge base.
     */
    KnowledgeBaseDTO update(KnowledgeBaseDTO knowledgeBaseDTO);

    /**
     * Find a knowledge base by its ID.
     *
     * @param datasetId Knowledge-base ID.
     * @return Knowledge-base details.
     */
    KnowledgeBaseDTO getByDatasetId(String datasetId);

    /**
     * Find knowledge bases by a collection of IDs.
     *
     * @param datasetIdList Collection of knowledge-base IDs.
     * @return Knowledge-base details.
     */
    List<KnowledgeBaseDTO> getByDatasetIdList(List<String> datasetIdList);

    /**
     * Delete a knowledge base by its ID.
     *
     * @param datasetId Knowledge-base ID.
     */
    void deleteByDatasetId(String datasetId);

    /**
     * Get RAG configuration information.
     *
     * @param ragModelId RAG model configuration ID.
     * @return RAG configuration information.
     */
    Map<String, Object> getRAGConfig(String ragModelId);

    /**
     * Get the RAG configuration for a knowledge base by ID.
     *
     * @param datasetId Knowledge-base ID.
     * @return RAG configuration.
     */
    Map<String, Object> getRAGConfigByDatasetId(String datasetId);

    /**
     * Get the RAG model list.
     *
     * @return The RAG model list.
     */
    List<ModelConfigEntity> getRAGModels();

    /**
     * Update knowledge-base statistics (called by the file service).
     *
     * @param datasetId  Knowledge-base ID.
     * @param docDelta   Change in document count.
     * @param chunkDelta Change in chunk count.
     * @param tokenDelta Change in token count.
     */
    void updateStatistics(String datasetId, Integer docDelta, Long chunkDelta, Long tokenDelta);
}
