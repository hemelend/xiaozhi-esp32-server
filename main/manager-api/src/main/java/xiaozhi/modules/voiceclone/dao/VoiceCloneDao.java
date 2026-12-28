package xiaozhi.modules.voiceclone.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import xiaozhi.modules.model.dto.VoiceDTO;
import xiaozhi.modules.voiceclone.entity.VoiceCloneEntity;

/**
 * Sound cloning
 */
@Mapper
public interface VoiceCloneDao extends BaseMapper<VoiceCloneEntity> {
    /**
     * Get a list of successfully trained speakers
     * 
     * @param modelId ModelID
     * @param userId  UserID
     * @return Trained Successful Sound List
     */
    List<VoiceDTO> getTrainSuccess(String modelId, Long userId);

}
