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
     * 会话时间（毫秒时间戳，供前端按本地时区显示）
     */
    private Long createdAtTimestamp;

    /**
     * 会话时间（库里的墙钟时间，不带时区）
     *
     * @deprecated 只用于兼容尚未升级的旧客户端，新代码一律读 {@link #createdAtTimestamp}。
     *             等旧版 web / App 淘汰后删除本字段。
     */
    @Deprecated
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
