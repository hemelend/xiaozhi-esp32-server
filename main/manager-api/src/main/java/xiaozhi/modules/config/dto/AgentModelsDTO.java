package xiaozhi.modules.config.dto;

import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "GetAgentModel configurationDTO")
public class AgentModelsDTO {

    @NotBlank(message = "DeviceMACAddressCannot be empty")
    @Schema(description = "DeviceMACAddress")
    private String macAddress;

    @NotBlank(message = "ClientIDCannot be empty")
    @Schema(description = "ClientID")
    private String clientId;

    @NotNull(message = "ClientAlreadyinstantiated  ModelCannot be empty")
    @Schema(description = "ClientAlreadyinstantiated  Model")
    private Map<String, String> selectedModule;
}
