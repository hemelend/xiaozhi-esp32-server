package xiaozhi.modules.timbre.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Audio Page Break ParametersDTO
 *
 * @author zjy
 * @since 2025-3-21
 */
@Data
@Schema(description = "VoicePageparameters")
public class TimbrePageDTO {

    @Schema(description = "Corresponding TTS ModelPrimary keyword")
    @NotBlank(message = "{timbre.ttsModelId.require}")
    private String ttsModelId;

    @Schema(description = "Voice name")
    private String name;

    @Schema(description = "Page number")
    private String page;

    @Schema(description = "ShowLimit")
    private String limit;
}
