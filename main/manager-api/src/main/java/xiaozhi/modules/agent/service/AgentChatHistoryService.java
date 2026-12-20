package xiaozhi.modules.agent.service;

import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.extension.repository.IRepository;

import xiaozhi.common.page.PageData;
import xiaozhi.modules.agent.dto.AgentChatHistoryDTO;
import xiaozhi.modules.agent.dto.AgentChatSessionDTO;
import xiaozhi.modules.agent.entity.AgentChatHistoryEntity;
import xiaozhi.modules.agent.vo.AgentChatHistoryUserVO;

/**
 * Smart chat log processingservice
 *
 * @author Goody
 * @version 1.0, 2025/4/30
 * @since 1.0.0
 */
public interface AgentChatHistoryService extends IRepository<AgentChatHistoryEntity> {

    /**
     * By Smart BodyIDGet Session List
     *
     * @param params Query parameters,OrganisationagentId,page,limit
     * @return Page Break Session List
     */
    PageData<AgentChatSessionDTO> getSessionListByAgentId(Map<String, Object> params);

    /**
     * By SessionIDGet Chat Record List
     *
     * @param agentId   SmartID
     * @param sessionId SessionID
     * @return Chat Record List
     */
    List<AgentChatHistoryDTO> getChatHistoryBySessionId(String agentId, String sessionId);

    /**
     * By SessionIDGet SmartID
     *
     * @param sessionId SessionID
     * @return SmartID
     */
    String getAgentIdBySessionId(String sessionId);

    /**
     * By Smart BodyIDRemove Chat Record
     *
     * @param agentId     SmartID
     * @param deleteAudio Delete Audio
     * @param deleteText  Delete Text
     */
    void deleteByAgentId(String agentId, Boolean deleteAudio, Boolean deleteText);

    /**
     * By Smart BodyIDGet Recent50Chat log data for users(Audio Data)
     *
     * @param agentId Smartid
     * @return Chat Record List(Only users)
     */
    List<AgentChatHistoryUserVO> getRecentlyFiftyByAgentId(String agentId);

    /**
     * Based on audio dataIDFetch chat content
     *
     * @param audioId Audioid
     * @return Chat content
     */
    String getContentByAudioId(String audioId);

    /**
     * Based on audioIDGet SmartID
     *
     * @param audioId AudioID
     * @return SmartID
     */
    String getAgentIdByAudioId(String audioId);


    /**
     * Query this audioidWhether or not to belong to this smart body
     *
     * @param audioId Audioid
     * @param agentId Audioid
     * @return T:belong to F:Not
     */
    boolean isAudioOwnedByAgent(String audioId,String agentId);
}
