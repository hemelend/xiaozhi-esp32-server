package xiaozhi.modules.agent.service;

import java.util.List;

import xiaozhi.modules.agent.dto.AgentVoicePrintSaveDTO;
import xiaozhi.modules.agent.dto.AgentVoicePrintUpdateDTO;
import xiaozhi.modules.agent.vo.AgentVoicePrintVO;

/**
 * Smart body voice texture processingservice
 *
 * @author zjy
 */
public interface AgentVoicePrintService {
    /**
     * Add a new voice print for the smart body
     *
     * @param dto Save smart body voice texture data
     * @return T:Success F:Failed
     */
    boolean insert(AgentVoicePrintSaveDTO dto);

    /**
     * Remove the voice print from the smart body finger
     *
     * @param userId       Current login userid
     * @param voicePrintId Soundprintsid
     * @return Success T:Success F:Failed
     */
    boolean delete(Long userId, String voicePrintId);

    /**
     * Retrieving all voice texting data of the specified smart body
     *
     * @param userId  Current login userid
     * @param agentId Smartid
     * @return Acoustic Data Collection
     */
    List<AgentVoicePrintVO> list(Long userId, String agentId);

    /**
     * Update voice texture data on smart body fingers
     *
     * @param userId Current login userid
     * @param dto    Modified Soundprint Data
     * @return Success T:Success F:Failed
     */
    boolean update(Long userId, AgentVoicePrintUpdateDTO dto);

}
