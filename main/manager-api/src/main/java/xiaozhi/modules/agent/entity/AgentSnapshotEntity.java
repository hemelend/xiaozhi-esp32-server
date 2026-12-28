package xiaozhi.modules.agent.entity;

import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@TableName("ai_agent_snapshot")
@Schema(description = "AgentConfigurationSnapshot")
public class AgentSnapshotEntity {

    @TableId(type = IdType.ASSIGN_UUID)
    @Schema(description = "Snapshot ID")
    private String id;

    @Schema(description = "AgentID")
    private String agentId;

    @Schema(description = "Belongs toUser ID")
    private Long userId;

    @Schema(description = "Version")
    private Integer versionNo;

    @Schema(description = "SnapshotDataJSON")
    private String snapshotData;

    @Schema(description = "ChangeFieldJSON")
    private String changedFields;

    @Schema(description = "Snapshot source")
    private String source;

    @Schema(description = "Restore source snapshotID")
    private String restoreFromSnapshotId;

    @Schema(description = "RestoresourceVersion")
    private Integer restoreFromVersionNo;

    @Schema(description = "Created by")
    private Long creator;

    @Schema(description = "Created at")
    private Date createdAt;

    @Schema(description = "SnapshotDataRedactionruleVersion")
    private Integer redactionVersion;
}
