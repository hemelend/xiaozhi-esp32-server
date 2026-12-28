package xiaozhi.modules.timbre.vo;

import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Audio Details PresentationVO
 *
 * @author zjy
 * @since 2025-3-21
 */
@Data
public class TimbreDetailsVO implements Serializable {
    @Schema(description = "Voiceid")
    private String id;

    @Schema(description = "Language")
    private String languages;

    @Schema(description = "Voice name")
    private String name;

    @Schema(description = "Remarks")
    private String remark;

    @Schema(description = "ReferenceAudioPath")
    private String referenceAudio;

    @Schema(description = "ReferenceText")
    private String referenceText;

    @Schema(description = "Sort")
    private Long sort;

    @Schema(description = "Corresponding TTS ModelPrimary keyword")
    private String ttsModelId;

    @Schema(description = "VoiceCode")
    private String ttsVoice;

    @Schema(description = "AudioPlayback address")
    private String voiceDemo;

}
