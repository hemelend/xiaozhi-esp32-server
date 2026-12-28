package xiaozhi.modules.agent.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.ResultMap;

import org.apache.ibatis.annotations.Select;
import xiaozhi.common.dao.BaseDao;
import xiaozhi.modules.agent.entity.AgentEntity;
import xiaozhi.modules.agent.vo.AgentInfoVO;

@Mapper
public interface AgentDao extends BaseDao<AgentEntity> {
    /**
     * Number of devices to acquire intelligence
     * 
     * @param agentId SmartID
     * @return Number of equipment
     */
    Integer getDeviceCountByAgentId(@Param("agentId") String agentId);

    /**
     * According to equipmentMACAddress Querying Default Smart Information for Corrupt Devices
     *
     * @param macAddress EquipmentMACAddress
     * @return Default smart body information
     */
    @Select(" SELECT a.* FROM ai_device d " +
            " LEFT JOIN ai_agent a ON d.agent_id = a.id " +
            " WHERE d.mac_address = #{macAddress} " +
            " ORDER BY d.id DESC LIMIT 1")
    @ResultMap("xiaozhi.modules.agent.dao.AgentDao.AgentEntityMap")
    AgentEntity getDefaultAgentByMacAddress(@Param("macAddress") String macAddress);

    /**
     * Based onidQuestionagentInformation,Include Plugin Information
     *
     * @param agentId SmartID
     */
    AgentInfoVO selectAgentInfoById(@Param("agentId") String agentId);

    /**
     * Lock in smart master records,Configure writing for serialization of the same smart body
     *
     * @param agentId SmartID
     */
    AgentEntity selectByIdForUpdate(@Param("agentId") String agentId);

    /**
     * Accurately write to the smart body fields covered by the snapshot,Including target snapshots. null Value.
     * Do not update your user,Create fields other than snapshots.
     *
     * @param agent Target snapshotd smart body applied
     * @return Lines affected
     */
    int updateSnapshotFields(@Param("agent") AgentEntity agent);
}
