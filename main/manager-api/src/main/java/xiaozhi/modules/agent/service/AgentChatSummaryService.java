package xiaozhi.modules.agent.service;

/**
 * Smart Chat Records Summary Service Interface
 */
public interface AgentChatSummaryService {

    /**
     * By SessionIDGenerate chat record summaries and save to smart body memory
     * 
     * @param sessionId SessionID
     * @return Save Results
     */
    boolean generateAndSaveChatSummary(String sessionId);

    /**
     * By SessionIDGenerate chat titles and save them
     *
     * @param sessionId SessionID
     * @return Success
     */
    boolean generateAndSaveChatTitle(String sessionId);
}