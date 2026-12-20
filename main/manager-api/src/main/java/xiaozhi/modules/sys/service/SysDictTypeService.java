package xiaozhi.modules.sys.service;

import java.util.List;
import java.util.Map;

import xiaozhi.common.page.PageData;
import xiaozhi.common.service.BaseService;
import xiaozhi.modules.sys.dto.SysDictTypeDTO;
import xiaozhi.modules.sys.entity.SysDictTypeEntity;
import xiaozhi.modules.sys.vo.SysDictTypeVO;

/**
 * Data Dictionary
 */
public interface SysDictTypeService extends BaseService<SysDictTypeEntity> {

    /**
     * Page Break for dictionary type information
     *
     * @param params Query parameters,Include page breaks and search conditions
     * @return Returns dictionary type data for page breaks
     */
    PageData<SysDictTypeVO> page(Map<String, Object> params);

    /**
     * Based onIDFetch dictionary type information
     *
     * @param id Dictionary TypeID
     * @return Returns dictionary type objects
     */
    SysDictTypeVO get(Long id);

    /**
     * Save dictionary type information
     *
     * @param dto Dictionary Type Data Transfer Object
     */
    void save(SysDictTypeDTO dto);

    /**
     * Update dictionary type information
     *
     * @param dto Dictionary Type Data Transfer Object
     */
    void update(SysDictTypeDTO dto);

    /**
     * Remove Dictionary Type Information
     *
     * @param ids Dictionary type to deleteIDarray
     */
    void delete(Long[] ids);

    /**
     * List all dictionary type information
     *
     * @return Return dictionary type list
     */
    List<SysDictTypeVO> list(Map<String, Object> params);
}