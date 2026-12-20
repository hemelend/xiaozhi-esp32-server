package xiaozhi.modules.agent.vo;

import lombok.Data;

import java.util.Date;

/**
 * Show smart body voice listVO
 */
@Data
public class AgentVoicePrintVO {

    /**
     * Primary Keyid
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
    /**
     * Created
     */
    private Date createDate;
}
