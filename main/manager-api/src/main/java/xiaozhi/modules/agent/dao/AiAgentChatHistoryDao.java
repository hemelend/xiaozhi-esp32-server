package xiaozhi.modules.agent.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import xiaozhi.modules.agent.entity.AgentChatHistoryEntity;

/**
 * {@link AgentChatHistoryEntity} Smart Chat HistoryDaoObject
 *
 * @author Goody
 * @version 1.0, 2025/4/30
 * @since 1.0.0
 */
@Mapper
public interface AiAgentChatHistoryDao extends BaseMapper<AgentChatHistoryEntity> {

    /**
     * By Smart BodyIDRemove Chat History
     *
     * @param agentId SmartID
     */
    void deleteHistoryByAgentId(String agentId);

    /**
     * By Smart BodyIDDelete AudioID
     *
     * @param agentId SmartID
     */
    void deleteAudioIdByAgentId(String agentId);

    /**
     * By Smart BodyIDGet All AudioIDList
     *
     * @param agentId SmartID
     * @return AudioIDList
     */
    List<String> getAudioIdsByAgentId(String agentId);

    /**
     * Batch delete audio
     *
     * @param audioIds AudioIDList
     */
    void deleteAudioByIds(@Param("audioIds") List<String> audioIds);
}
