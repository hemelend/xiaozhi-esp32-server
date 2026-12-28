package xiaozhi.modules.agent.dto;

import java.util.Date;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Smart Chat RecordDTO
 */
@Data
@Schema(description = "AgentChat history")
public class AgentChatHistoryDTO {
    @Schema(description = "创建时间（毫秒时间戳，供前端按本地时区显示）")
    private Long createdAtTimestamp;

    @Schema(description = "创建时间（兼容字段，旧客户端使用）")
    @Deprecated
    private Date createdAt;

    @Schema(description = "MessageType: 1-User, 2-Agent")
    private Byte chatType;

    @Schema(description = "ChatContent")
    private String content;

    @Schema(description = "AudioID")
    private String audioId;

    @Schema(description = "MACAddress")
    private String macAddress;
}
