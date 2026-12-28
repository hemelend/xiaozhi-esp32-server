package xiaozhi.modules.device.entity;

import java.util.Date;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("ai_device")
@Schema(description = "Device information")
public class DeviceEntity {

    @TableId(type = IdType.ASSIGN_UUID)
    @Schema(description = "ID")
    private String id;

    @Schema(description = "Associated withUser ID")
    private Long userId;

    @Schema(description = "MACAddress")
    private String macAddress;

    @Schema(description = "Last connected at")
    private Date lastConnectedAt;

    @Schema(description = "Automatic update switch (0: disabled / 1: enabled)")
    private Integer autoUpdate;

    @Schema(description = "Device hardware model")
    private String board;

    @Schema(description = "DeviceAlias")
    private String alias;

    @Schema(description = "AgentID")
    private String agentId;

    @Schema(description = "Firmware version")
    private String appVersion;

    @Schema(description = "Sort")
    private Integer sort;

    @Schema(description = "Updated by")
    @TableField(fill = FieldFill.UPDATE)
    private Long updater;

    @Schema(description = "Updated at")
    @TableField(fill = FieldFill.UPDATE)
    private Date updateDate;

    @Schema(description = "Created by")
    @TableField(fill = FieldFill.INSERT)
    private Long creator;

    @Schema(description = "Created at")
    @TableField(fill = FieldFill.INSERT)
    private Date createDate;
}
