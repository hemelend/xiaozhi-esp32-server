package xiaozhi.modules.device.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * Query all devicesDTO
 *
 * @author zjy
 * @since 2025-3-21
 */
@Data
@Schema(description = "QueryallDevice  DTO")
public class DevicePageUserDTO {

    @Schema(description = "Devicekeywordkeyword")
    private String keywords;

    @Schema(description = "Page number")
    @Min(value = 0, message = "{page.number}")
    private String page;

    @Schema(description = "ShowLimit")
    @Min(value = 0, message = "{limit.number}")
    private String limit;
}
