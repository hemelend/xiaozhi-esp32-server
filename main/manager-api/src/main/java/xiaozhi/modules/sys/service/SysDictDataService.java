package xiaozhi.modules.sys.service;

import java.util.List;
import java.util.Map;

import xiaozhi.common.page.PageData;
import xiaozhi.common.service.BaseService;
import xiaozhi.modules.sys.dto.SysDictDataDTO;
import xiaozhi.modules.sys.entity.SysDictDataEntity;
import xiaozhi.modules.sys.vo.SysDictDataItem;
import xiaozhi.modules.sys.vo.SysDictDataVO;

/**
 * Data Dictionary
 */
public interface SysDictDataService extends BaseService<SysDictDataEntity> {

    /**
     * Page Break Query Data Dictionary Information
     *
     * @param params Query parameters,Include page breaks and search conditions
     * @return Returns the page search results of the data dictionary
     */
    PageData<SysDictDataVO> page(Map<String, Object> params);

    /**
     * Based onIDGet Data Dictionary Entity
     *
     * @param id Only identifier for the data dictionary entity
     * @return Returns details of the data dictionary entity
     */
    SysDictDataVO get(Long id);

    /**
     * Save new data dictionary entries
     *
     * @param dto Save data transfer objects for data dictionary entries
     */
    void save(SysDictDataDTO dto);

    /**
     * Update data dictionary entries
     *
     * @param dto Update data transfer objects for data dictionary entries
     */
    void update(SysDictDataDTO dto);

    /**
     * Remove Data Dictionary Entry
     *
     * @param ids Data dictionary entries to deleteIDarray
     */
    void delete(Long[] ids);

    /**
     * By dictionary typeIDRemove corresponding dictionary data
     *
     * @param dictTypeId Dictionary TypeID
     */
    void deleteByTypeId(Long dictTypeId);

    /**
     * Get the dictionary data list by dictionary type
     *
     * @param dictType Dictionary Type
     * @return Return dictionary data list
     */
    List<SysDictDataItem> getDictDataByType(String dictType);

}