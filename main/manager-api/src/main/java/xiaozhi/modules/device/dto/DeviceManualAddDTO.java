package xiaozhi.modules.device.dto;

import lombok.Data;

@Data
public class DeviceManualAddDTO {
    private String agentId;
    private String board;        // Device Model
    private String appVersion;   // Solidware Version
    private String macAddress;   // MacAddress
} 