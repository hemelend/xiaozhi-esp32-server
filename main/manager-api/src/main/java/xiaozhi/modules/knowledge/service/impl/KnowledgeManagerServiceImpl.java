package xiaozhi.modules.knowledge.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xiaozhi.modules.knowledge.service.KnowledgeBaseService;
import xiaozhi.modules.knowledge.service.KnowledgeFilesService;
import xiaozhi.modules.knowledge.service.KnowledgeManagerService;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class KnowledgeManagerServiceImpl implements KnowledgeManagerService {

    private final KnowledgeBaseService knowledgeBaseService;
    private final KnowledgeFilesService knowledgeFilesService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDatasetWithFiles(String datasetId) {
        log.info("=== CascadeDeleteStart: datasetId={} ===", datasetId);

        // 1. File services first.,Clear all document records in the data set (Ham RAGFlow End)
        log.info("Step 1: ClearAssociated withDocument...");
        knowledgeFilesService.deleteDocumentsByDatasetId(datasetId);

        // 2. Call the knowledge base service again,Total cancellation of data sets (Ham RAGFlow End)
        log.info("Step 2: DeleteDatasetSubject...");
        knowledgeBaseService.deleteByDatasetId(datasetId);

        log.info("=== CascadeDeleted successfully: datasetId={} ===", datasetId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteDatasetsWithFiles(List<String> datasetIds) {
        if (datasetIds == null || datasetIds.isEmpty())
            return;
        log.info("=== Batch CascadesDeleteStart: count={} ===", datasetIds.size());
        for (String id : datasetIds) {
            deleteDatasetWithFiles(id);
        }
    }
}
