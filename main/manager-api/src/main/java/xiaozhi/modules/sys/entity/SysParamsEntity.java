package xiaozhi.modules.sys.entity;

import java.util.Date;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;
import lombok.EqualsAndHashCode;
import xiaozhi.common.entity.BaseEntity;

/**
 * Parameter Management
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_params")
public class SysParamsEntity extends BaseEntity {
    /**
     * Parameter Encoding
     */
    private String paramCode;
    /**
     * Parameter Value
     */
    private String paramValue;
    /**
     * Value Type:string-String,number-Numbers,boolean-Boolean,array-array
     */
    private String valueType;
    /**
     * Type 0:System Parameters 1:Non-system parameters
     */
    private Integer paramType;
    /**
     * Remarks
     */
    private String remark;
    /**
     * Updateer
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updater;
    /**
     * Update Time
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateDate;

}