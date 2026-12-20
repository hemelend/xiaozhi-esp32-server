package xiaozhi.modules.agent.dto;

import java.time.LocalDateTime;

import lombok.Data;

/**
 * Smart Session ListDTO
 */
@Data
public class AgentChatSessionDTO {
    /**
     * SessionID
     */
    private String sessionId;

    /**
     * Session Time
     */
    private LocalDateTime createdAt;

    /**
     * Number of chat bars
     */
    private Integer chatCount;

    /**
     * Session Title
     */
    private String title;
}