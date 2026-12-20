package xiaozhi.modules.agent.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

/**
 * The object returned from the voice recognition interface
 */
@Data
public class IdentifyVoicePrintResponse {
    /**
     * Best Matched Soundprintid
     */
    @JsonProperty("speaker_id")
    private String speakerId;
    /**
     * Scores of soundprints
     */
    private Double score;
}
