package xiaozhi.modules.sys.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * Dictionary TypeVO
 */
@Data
@Schema(description = "Dictionary typeVO")
public class SysDictTypeVO implements Serializable {
    @Schema(description = "Primary keyword")
    private Long id;

    @Schema(description = "Dictionary type")
    private String dictType;

    @Schema(description = "Dictionary name")
    private String dictName;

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
