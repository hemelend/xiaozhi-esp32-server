package xiaozhi.modules.agent.dto;

import lombok.Data;

/**
 * Changed the smart body voice printdto
 *
 * @author zjy
 */
@Data
public class AgentVoicePrintUpdateDTO {
    /**
     * Smart Body Soundprintid
     */
    private String id;
    /**
     * Audio Fileid
     */
    private String audioId;
    /**
     * Name of person from whose voice it is.
     */
    private String sourceName;
    /**
     * The person who described the origin of the voice.
     */
    private String introduce;
}
