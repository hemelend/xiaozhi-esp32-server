package xiaozhi.modules.model.dto;

import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "VoiceInformation")
public class VoiceDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "Voice ID")
    private String id;

    @Schema(description = "Voice name")
    private String name;

    @Schema(description = "AudioPlayback address")
    private String voiceDemo;

    @Schema(description = "LanguageType")
    private String languages;

    @Schema(description = "Whether as Cloned voice")
    private Boolean isClone;

    // Add a double-parameter construction function,Keep Backward Compatibility
    public VoiceDTO(String id, String name) {
        this.id = id;
        this.name = name;
        this.voiceDemo = null;
        this.languages = null;
        this.isClone = false; // Default is not a clone
    }

    // Add Three Parameter Construct Functions,For Normal Sound
    public VoiceDTO(String id, String name, String voiceDemo) {
        this.id = id;
        this.name = name;
        this.voiceDemo = voiceDemo;
        this.languages = null;
        this.isClone = false;
    }

}
