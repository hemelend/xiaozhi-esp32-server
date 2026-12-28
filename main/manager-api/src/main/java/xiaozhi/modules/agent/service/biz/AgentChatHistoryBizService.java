package xiaozhi.modules.agent.service.biz;

import xiaozhi.modules.agent.dto.AgentChatHistoryReportDTO;

/**
 * Smart chat historical business logic layer
 *
 * @author Goody
 * @version 1.0, 2025/4/30
 * @since 1.0.0
 */
public interface AgentChatHistoryBizService {

    /**
     * How to talk.
     *
     * @param agentChatHistoryReportDTO Enter object containing information required for chat reporting
     *                                  For example::EquipmentMACAddress,File Type,Content
     * @return Upload Results,trueIt means success.,falseFor failure
     */
    Boolean report(AgentChatHistoryReportDTO agentChatHistoryReportDTO);
}
