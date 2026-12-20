package xiaozhi.modules.voiceclone.dto;

import java.util.Date;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Sound clone responseDTO
 * To show forward sound cloning information,Include model and user names
 */
@Data
@Schema(description = "VoiceCloneResponseDTO")
public class VoiceCloneResponseDTO {

    @Schema(description = "Unique identifier")
    private String id;

    @Schema(description = "Voicename")
    private String name;

    @Schema(description = "Modelid")
    private String modelId;

    @Schema(description = "Model name")
    private String modelName;

    @Schema(description = "Voiceid")
    private String voiceId;

    @Schema(description = "Language")
    private String languages;

    @Schema(description = "User ID(Associated withUserTable)")
    private Long userId;

    @Schema(description = "Username")
    private String userName;

    @Schema(description = "Training status: 0 pending, 1 training, 2 succeeded, 3 failed")
    private Integer trainStatus;

    @Schema(description = "Training error reason")
    private String trainError;

    @Schema(description = "Created at")
    private Date createDate;

    @Schema(description = "WhetherHasAudio data")
    private Boolean hasVoice;
}
