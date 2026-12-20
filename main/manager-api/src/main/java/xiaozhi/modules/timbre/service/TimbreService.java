package xiaozhi.modules.timbre.service;

import java.util.List;

import xiaozhi.common.page.PageData;
import xiaozhi.common.service.BaseService;
import xiaozhi.modules.model.dto.VoiceDTO;
import xiaozhi.modules.timbre.dto.TimbreDataDTO;
import xiaozhi.modules.timbre.dto.TimbrePageDTO;
import xiaozhi.modules.timbre.entity.TimbreEntity;
import xiaozhi.modules.timbre.vo.TimbreDetailsVO;

/**
 * Voice service definition.
 *
 * @author zjy
 * @since 2025-3-21
 */
public interface TimbreService extends BaseService<TimbreEntity> {
    /**
     * Get a paginated list of voices for the specified TTS provider.
     *
     * @param dto Pagination and search parameters.
     * @return Paginated voice list.
     */
    PageData<TimbreDetailsVO> page(TimbrePageDTO dto);

    /**
     * Get voice details by ID.
     *
     * @param timbreId Voice table ID.
     * @return Voice information.
     */
    TimbreDetailsVO get(String timbreId);

    /**
     * Save voice information.
     *
     * @param dto Data to save.
     */
    void save(TimbreDataDTO dto);

    /**
     * Save voice information.
     *
     * @param timbreId ID to update.
     * @param dto      Data to update.
     */
    void update(String timbreId, TimbreDataDTO dto);

    /**
     * Delete multiple voices.
     *
     * @param ids List of voice IDs to delete.
     */
    void delete(String[] ids);

    List<VoiceDTO> getVoiceNames(String ttsModelId, String voiceName);

    /**
     * Get the first valid language configured for a standard or cloned voice.
     *
     * @param id Voice ID.
     * @return Default language, or null if the voice does not exist or has no valid language.
     */
    String getDefaultLanguageById(String id);

    /**
     * Get the voice name by ID.
     *
     * @param id Voice ID.
     * @return Voice name.
     */
    String getTimbreNameById(String id);

    /**
     * Get voice information by voice code.
     *
     * @param ttsModelId Voice model ID.
     * @param voiceCode  Voice code.
     * @return Voice information.
     */
    VoiceDTO getByVoiceCode(String ttsModelId, String voiceCode);
}
