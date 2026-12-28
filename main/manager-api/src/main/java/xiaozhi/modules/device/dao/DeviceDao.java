package xiaozhi.modules.device.dao;

import java.util.Date;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import xiaozhi.modules.device.entity.DeviceEntity;

@Mapper
public interface DeviceDao extends BaseMapper<DeviceEntity> {
    /**
     * Last time to access all devices in this smart body
     * 
     * @param agentId Smartid
     * @return
     */
    Date getAllLastConnectedAtByAgentId(String agentId);

}