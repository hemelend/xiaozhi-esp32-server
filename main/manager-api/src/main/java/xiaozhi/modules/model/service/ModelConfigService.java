package xiaozhi.modules.model.service;

import java.util.List;
import java.util.Map;

import xiaozhi.common.page.PageData;
import xiaozhi.common.service.BaseService;
import xiaozhi.modules.model.dto.LlmModelBasicInfoDTO;
import xiaozhi.modules.model.dto.ModelBasicInfoDTO;
import xiaozhi.modules.model.dto.ModelConfigBodyDTO;
import xiaozhi.modules.model.dto.ModelConfigDTO;
import xiaozhi.modules.model.entity.ModelConfigEntity;

public interface ModelConfigService extends BaseService<ModelConfigEntity> {

    List<ModelBasicInfoDTO> getModelCodeList(String modelType, String modelName);

    List<LlmModelBasicInfoDTO> getLlmModelCodeList(String modelName);

    PageData<ModelConfigDTO> getPageList(String modelType, String modelName, String page, String limit);

    ModelConfigDTO add(String modelType, String provideCode, ModelConfigBodyDTO modelConfigBodyDTO);

    ModelConfigDTO edit(String modelType, String provideCode, String id, ModelConfigBodyDTO modelConfigBodyDTO);

    void delete(String id);

    /**
     * Based onIDGet Model Name
     * 
     * @param id ModelID
     * @return Model Name
     */
    String getModelNameById(String id);

    /**
     * Based onIDGet Model Configuration
     * 
     * @param id ModelID
     * @return Model Configuration Entity
     */
    ModelConfigEntity getModelByIdFromCache(String id);

    /**
     * Set Default Model
     *
     * @param modelType Model Type
     * @param isDefault Whether to Default(1:Yes.,0:Yes)
     */
    void setDefaultModel(String modelType, int isDefault);

    /**
     * Access to eligibleTTSPlatform List
     *
     * @return TTSPlatform List(idandmodelName)
     */
    List<Map<String, Object>> getTtsPlatformList();

    /**
     * Get all enabled model configurations according to model type
     *
     * @param modelType Model Type(Like:LLM, TTS, ASRWait.)
     * @return Enabled Model Configuration List
     */
    List<ModelConfigEntity> getEnabledModelsByType(String modelType);
}
