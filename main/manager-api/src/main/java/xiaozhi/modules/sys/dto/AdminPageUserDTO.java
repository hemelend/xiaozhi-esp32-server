package xiaozhi.modules.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * Parameters for administrator page break usersDTO
 *
 * @author zjy
 * @since 2025-3-21
 */
@Data
@Schema(description = "AdministratorPageUser  parametersDTO")
public class AdminPageUserDTO {

    @Schema(description = "Mobile numberCode")
    private String mobile;

    @Schema(description = "Page number")
    @Min(value = 0, message = "{sort.number}")
    private String page;

    @Schema(description = "ShowLimit")
    @Min(value = 0, message = "{sort.number}")
    private String limit;
}
