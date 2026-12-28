package xiaozhi.modules.agent.entity;

import java.util.Date;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * Smart Body Voice Table
 *
 * @author zjy
 */
@TableName(value = "ai_agent_voice_print")
@Data
public class AgentVoicePrintEntity {
    /**
     * Primary Keyid
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    /**
     * Associated smart bodyid
     */
    private String agentId;
    /**
     * Associated audioid
     */
    private String audioId;
    /**
     * Name of person from whose voice it is.
     */
    private String sourceName;
    /**
     * The person who described the origin of the voice.
     */
    private String introduce;

    /**
     * Creator
     */
    @TableField(fill = FieldFill.INSERT)
    private Long creator;
    /**
     * Created
     */
    @TableField(fill = FieldFill.INSERT)
    private Date createDate;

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
