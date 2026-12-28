package xiaozhi.modules.sys.service;

import java.util.List;
import java.util.Map;

import xiaozhi.common.page.PageData;
import xiaozhi.common.service.BaseService;
import xiaozhi.modules.sys.dto.SysParamsDTO;
import xiaozhi.modules.sys.entity.SysParamsEntity;

/**
 * Parameter Management
 */
public interface SysParamsService extends BaseService<SysParamsEntity> {

    PageData<SysParamsDTO> page(Map<String, Object> params);

    List<SysParamsDTO> list(Map<String, Object> params);

    SysParamsDTO get(Long id);

    void save(SysParamsDTO dto);

    void update(SysParamsDTO dto);

    void delete(String[] ids);

    /**
     * Encoding by Parameters,Retrieving argumentsvalueValue
     *
     * @param paramCode Parameter Encoding
     * @param fromCache Whether to fetch from cache
     */
    String getValue(String paramCode, Boolean fromCache);

    /**
     * Encoding by Parameters,AccessvalueYes.ObjectObject
     *
     * @param paramCode Parameter Encoding
     * @param clazz     ObjectObject
     */
    <T> T getValueObject(String paramCode, Class<T> clazz);

    /**
     * Encoding by Parameters,Updatevalue
     *
     * @param paramCode  Parameter Encoding
     * @param paramValue Parameter Value
     */
    int updateValueByCode(String paramCode, String paramValue);

    /**
     * Initialise Server Key
     */
    void initServerSecret();

    /**
     * Get System Functions Menu Configuration
     *
     * @param fromCache Whether to retrieve from cache
     * @return System Functions Menu ConfigurationJSONString
     */
    String getSystemWebMenu(boolean fromCache);

    /**
     * Update System Functions Menu Configuration(Autoprocessing related plugin cleanup)
     *
     * @param configJson New System Functions Menu ConfigurationJSON
     */
    void updateSystemWebMenu(String configJson);
}
