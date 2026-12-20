package xiaozhi.modules.knowledge.task;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import xiaozhi.modules.knowledge.service.KnowledgeFilesService;

/**
 * Knowledge base document status synchronized timed task
 *
 * Role:
 * 1. AutoScan in "RUNNING" (Parsing) Status Document
 * 2. Call RAGFlow Interface to get up to date
 * 3. State Flip (RUNNING -> SUCCESS/FAIL) Time,Synchronize update of database
 * 4. [Chile] When parsing successful,Compensating updated statistical information on the knowledge base (TokenCount)
 */
@Component
@AllArgsConstructor
@Slf4j
public class DocumentStatusSyncTask {

    private final KnowledgeFilesService knowledgeFilesService;

    /**
     * Every 30 Run sync once in seconds
     * Adopt fixedDelay,Make sure it's done last time. 30 The next one starts in seconds.,Prevention of backlog
     */
    @Scheduled(fixedDelay = 30000)
    public void syncRunningDocuments() {
        try {
            // log.debug("StartImplementationDocumentStatusSyncTasks...");
            knowledgeFilesService.syncRunningDocuments();
        } catch (Exception e) {
            log.error("DocumentStatusSyncTasksException", e);
        }
    }
}
