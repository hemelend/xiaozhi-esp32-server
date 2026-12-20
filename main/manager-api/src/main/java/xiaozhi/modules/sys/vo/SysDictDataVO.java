package xiaozhi.modules.sys.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * Dictionary DataVO
 */
@Data
@Schema(description = "Dictionary dataVO")
public class SysDictDataVO implements Serializable {
    @Schema(description = "Primary keyword")
    private Long id;

    @Schema(description = "Dictionary typeID")
    private Long dictTypeId;

    @Schema(description = "Dictionary label")
    private String dictLabel;

    @Schema(description = "Dictionary value")
    private String dictValue;

    @Schema(description = "Remarks")
    private String remark;

    @Schema(description = "Sort")
    private Integer sort;

    @Schema(description = "Created by")
    private Long creator;

    @Schema(description = "Created byname")
    private String creatorName;

    @Schema(description = "Created at")
    private Date createDate;

    @Schema(description = "Updated by")
    private Long updater;

    @Schema(description = "Updated byname")
    private String updaterName;

    @Schema(description = "Updated at")
    private Date updateDate;
}
