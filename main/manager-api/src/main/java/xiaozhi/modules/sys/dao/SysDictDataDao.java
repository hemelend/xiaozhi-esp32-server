package xiaozhi.modules.sys.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;
import xiaozhi.common.dao.BaseDao;
import xiaozhi.modules.sys.entity.SysDictDataEntity;
import xiaozhi.modules.sys.vo.SysDictDataItem;

/**
 * Dictionary Data
 */
@Mapper
public interface SysDictDataDao extends BaseDao<SysDictDataEntity> {

    List<SysDictDataItem> getDictDataByType(String dictType);

    /**
     * By dictionary typeIDGet dictionary type encoding
     *
     * @param dictTypeId Dictionary TypeID
     * @return Dictionary type encoding
     */
    String getTypeByTypeId(Long dictTypeId);

    /**
     * By Dictionary DataIDCollapse fetching dictionary-type encoding group
     */
    List<String> getDictTypesByIdList(@Param("dictDataIdlist") List<Long> dictDataIdList);
}
