package xiaozhi.modules.agent.dto;

import lombok.Data;

/**
 * The one that keeps the smart body.dto
 *
 * @author zjy
 */
@Data
public class AgentVoicePrintSaveDTO {
    /**
     * Associated smart bodyid
     */
    private String agentId;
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
