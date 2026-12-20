package xiaozhi.modules.llm.service;

/**
 * LLM service interface.
 * Supports calls to multiple large language models.
 */
public interface LLMService {

    /**
     * Generate a chat-history summary.
     *
     * @param conversation   Conversation content.
     * @param promptTemplate Prompt template.
     * @return Summary.
     */
    String generateSummary(String conversation, String promptTemplate);

    /**
     * Generate a chat-history summary using the default prompt.
     *
     * @param conversation Conversation content.
     * @return Summary.
     */
    String generateSummary(String conversation);

    /**
     * Generate a chat-history summary using the specified model ID.
     *
     * @param conversation Conversation content.
     * @param modelId      Model ID.
     * @return Summary.
     */
    String generateSummaryWithModel(String conversation, String modelId);

    /**
     * Generate a chat-history summary using the specified model ID and prompt template.
     *
     * @param conversation   Conversation content.
     * @param promptTemplate Prompt template.
     * @param modelId        Model ID.
     * @return Summary.
     */
    String generateSummary(String conversation, String promptTemplate, String modelId);

    /**
     * Generate a chat-history summary, incorporating historical memory.
     *
     * @param conversation   Conversation content.
     * @param historyMemory  Historical memory.
     * @param promptTemplate Prompt template.
     * @param modelId        Model ID.
     * @return Summary.
     */
    String generateSummaryWithHistory(String conversation, String historyMemory, String promptTemplate, String modelId);

    /**
     * Check whether the service is available.
     *
     * Whether the service is available.
     */
    boolean isAvailable();

    /**
     * Check whether the service for the specified model is available.
     *
     * @param modelId Model ID.
     * @return Whether the service is available.
     */
    boolean isAvailable(String modelId);

    /**
     * Generate a session title.
     *
     * @param conversation Conversation content.
     * @param modelId      Model ID.
     * @return Title (about 15 characters).
     */
    String generateTitle(String conversation, String modelId);
}
