package xiaozhi.modules.agent.vo;

import java.util.Date;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import xiaozhi.modules.agent.dto.AgentSnapshotDataDTO;

@Data
@Schema(description = "AgentConfigurationSnapshot")
public class AgentSnapshotVO {
    private String id;
    private String agentId;
    @Schema(description = "Belongs toUser IDTableIconTheSnapshotOwner  AgentallWho")
    private Long userId;
    private Integer versionNo;
    private List<String> changedFields;
    private List<String> fieldOrder;
    private String source;
    @Schema(description = "Restore source snapshotIDonlyRestoreResultVersionHasValue")
    private String restoreFromSnapshotId;
    @Schema(description = "RestoresourceVersiononlyRestoreResultVersionHasValue")
    private Integer restoreFromVersionNo;
    @Schema(description = "Created byTableShow Trigger ThisSnapshotWriting  OperationPeople")
    private Long creator;
    private Date createdAt;
    private AgentSnapshotDataDTO snapshotData;
    private AgentSnapshotDataDTO afterSnapshotData;
    @Schema(description = "RestorePreviewCorresponding  RedactionCurrentConfigurationonlyDetailsAPIHasValue")
    private AgentSnapshotDataDTO currentSnapshotData;
    @Schema(description = "RestorePreviewCorresponding  CurrentConfigurationStatusFingerprintonlyDetailsAPIHasValue")
    private String currentStateToken;
}
