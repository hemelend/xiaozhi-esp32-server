package xiaozhi.modules.sys.vo;

import java.util.Date;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * The administrator page shows the user'sVO
 * @ zjy
 *
 * @since 2025-3-25
 */
@Data
public class AdminPageUserVO {

    @Schema(description = "Devicecount")
    private String deviceCount;

    @Schema(description = "Mobile numberCode")
    private String mobile;

    @Schema(description = "Status")
    private Integer status;

    @Schema(description = "Userid")
    private String userid;

    @Schema(description = "RegistrationTime")
    private Date createDate;
}
