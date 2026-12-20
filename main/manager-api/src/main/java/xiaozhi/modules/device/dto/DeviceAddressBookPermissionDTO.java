package xiaozhi.modules.device.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Update device address-book permission")
public class DeviceAddressBookPermissionDTO {

    @NotBlank(message = "MACAddressCannot be empty")
    @Schema(description = "Local device MAC address")
    private String macAddress;

    @NotBlank(message = "targetMACAddressCannot be empty")
    @Schema(description = "Remote device MAC address")
    private String targetMac;

    @Schema(description = "Whether calls are permitted")
    private Boolean hasPermission;
}
