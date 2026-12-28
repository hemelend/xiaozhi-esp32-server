package xiaozhi.modules.config.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "GetAgentReplacement wordsDTO")
public class CorrectWordsDTO {

    @NotBlank(message = "DeviceMACAddressCannot be empty")
    @Schema(description = "DeviceMACAddress")
    private String macAddress;
}
