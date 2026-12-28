package xiaozhi.modules.voiceclone.service;

import java.util.List;
import java.util.Map;

import org.springframework.web.multipart.MultipartFile;

import xiaozhi.common.page.PageData;
import xiaozhi.common.service.BaseService;
import xiaozhi.modules.voiceclone.dto.VoiceCloneDTO;
import xiaozhi.modules.voiceclone.dto.VoiceCloneResponseDTO;
import xiaozhi.modules.voiceclone.entity.VoiceCloneEntity;

/**
 * Sound cloning management
 */
public interface VoiceCloneService extends BaseService<VoiceCloneEntity> {

    /**
     * Page Break Query
     */
    PageData<VoiceCloneEntity> page(Map<String, Object> params);

    /**
     * Save Sound Cloning
     */
    void save(VoiceCloneDTO dto);

    /**
     * Batch Delete
     */
    void delete(String[] ids);

    /**
     * By UserIDQuery Sound Cloning List
     * 
     * @param userId UserID
     * @return Sound Cloning List
     */
    List<VoiceCloneEntity> getByUserId(Long userId);

    /**
     * Page Break Query List of Sound Clonings with Model Names and User Names
     */
    PageData<VoiceCloneResponseDTO> pageWithNames(Map<String, Object> params);

    /**
     * Based onIDQuery voice cloning information with model names and user names
     */
    VoiceCloneResponseDTO getByIdWithNames(String id);

    /**
     * By UserIDQuery the sound cloning list with model names
     */
    List<VoiceCloneResponseDTO> getByUserIdWithNames(Long userId);

    /**
     * Upload audio files
     */
    void uploadVoice(String id, MultipartFile voiceFile) throws Exception;

    /**
     * Update sound cloning name
     */
    void updateName(String id, String name);

    /**
     * Get Audio Data
     */
    byte[] getVoiceData(String id);

    /**
     * Cloning Audio,Call the Volcanic Engine for speech-repeat training.
     * 
     * @param cloneId Voice cloning recordsID
     */
    void cloneAudio(String cloneId);
}
