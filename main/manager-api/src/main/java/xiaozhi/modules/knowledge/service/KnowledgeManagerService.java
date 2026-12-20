package xiaozhi.modules.knowledge.service;

import java.util.List;

/**
 * Knowledge base modular area organization services
 * Used to process cross KnowledgeBase and KnowledgeFiles Complex business processes,It's over. Service Revolving dependence between countries.
 */
public interface KnowledgeManagerService {

    /**
     * Cascade delete the knowledge base and all documents attached to it (Including local DB and RAGFlow Remote Data)
     * 
     * @param datasetId Knowledge base ID
     */
    void deleteDatasetWithFiles(String datasetId);

    /**
     * Batch cascade remove knowledge base
     * 
     * @param datasetIds Knowledge base ID List
     */
    void batchDeleteDatasetsWithFiles(List<String> datasetIds);
}
