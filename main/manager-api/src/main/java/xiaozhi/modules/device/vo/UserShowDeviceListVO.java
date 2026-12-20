package xiaozhi.modules.device.vo;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "UserShowDevice listVO")
public class UserShowDeviceListVO {

    @Schema(description = "appVersion")
    private String appVersion;

    @Schema(description = "Bound username")
    private String bindUserName;

    @Schema(description = "Devicemodel")
    private String deviceType;

    @Schema(description = "Devicemodel(board)")
    private String board;

    @Schema(description = "Device unique identifier")
    private String id;

    @Schema(description = "macAddress")
    private String macAddress;

    @Schema(description = "DeviceAlias")
    private String alias;

    @Schema(description = "AutomaticUpdateSwitch(0disabled/1enabled)")
    private Integer autoUpdate;

    @Schema(description = "Most recent conversation time")
    private String recentChatTime;

    @Schema(description = "Last connection timestamp (milliseconds)", type = "string", example = "1783689702000")
    private Long lastConnectedAtTimestamp;

    @Schema(description = "Binding timestamp (milliseconds)", type = "string", example = "1783689702000")
    private Long createDateTimestamp;

    @Schema(description = "Binding time (compatibility field; use createDateTimestamp)", deprecated = true)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC")
    private Date createDate;

}
