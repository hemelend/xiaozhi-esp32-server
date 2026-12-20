package xiaozhi.modules.sys.dao;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import xiaozhi.common.dao.BaseDao;
import xiaozhi.modules.sys.entity.SysParamsEntity;

/**
 * Parameter Management
 */
@Mapper
public interface SysParamsDao extends BaseDao<SysParamsEntity> {
    /**
     * Encoding by Parameters,Questionvalue
     *
     * @param paramCode Parameter Encoding
     * @return Parameter Value
     */
    String getValueByCode(String paramCode);

    /**
     * Fetching argument encoding list
     *
     * @param ids ids
     * @return Return argument encoding list
     */
    List<String> getParamCodeList(String[] ids);

    /**
     * Encoding by Parameters,Updatevalue
     *
     * @param paramCode  Parameter Encoding
     * @param paramValue Parameter Value
     */
    int updateValueByCode(@Param("paramCode") String paramCode, @Param("paramvalue") String paramValue);
}
