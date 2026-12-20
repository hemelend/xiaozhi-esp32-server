package xiaozhi.modules.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "AgentSnapshotPageQueryparameters")
public class AgentSnapshotPageDTO {
    @Schema(description = "CurrentPage numberfrom1Start", example = "1")
    private Integer page = 1;

    @Schema(description = "Per pagecount", example = "10")
    private Integer limit = 10;

    @Schema(description = "VersionanchoronlyQuerySmall at etc. at TheVersion  historySnapshot", example = "20")
    private Integer maxVersionNo;

    public int pageOrDefault() {
        return page == null || page < 1 ? 1 : page;
    }

    public int limitOrDefault() {
        if (limit == null || limit < 1) {
            return 10;
        }
        return limit;
    }
}
