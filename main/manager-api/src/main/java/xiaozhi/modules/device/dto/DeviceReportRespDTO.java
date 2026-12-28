package xiaozhi.modules.device.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Schema(description = "Device OTA version check response containing activation-code information")
public class DeviceReportRespDTO {
    @Schema(description = "ServiceParserTime")
    private ServerTime server_time;

    @Schema(description = "Activation code")
    private Activation activation;

    @Schema(description = "ErrorInformation")
    private String error;

    @Schema(description = "Firmware versionInformation")
    private Firmware firmware;

    @Schema(description = "WebSocketConfiguration")
    private Websocket websocket;

    @Schema(description = "MQTT GatewayConfiguration")
    private MQTT mqtt;

    @Getter
    @Setter
    public static class Firmware {
        @Schema(description = "Version")
        private String version;
        @Schema(description = "DownloadAddress")
        private String url;
    }

    public static DeviceReportRespDTO createError(String message) {
        DeviceReportRespDTO resp = new DeviceReportRespDTO();
        resp.setError(message);
        return resp;
    }

    @Setter
    @Getter
    public static class Activation {
        @Schema(description = "Activation code")
        private String code;

        @Schema(description = "Activation codeInformation: ActivateAddress")
        private String message;

        @Schema(description = "Challenge code")
        private String challenge;
    }

    @Getter
    @Setter
    public static class ServerTime {
        @Schema(description = "Timestamp")
        private Long timestamp;

        @Schema(description = "Time zone")
        private String timeZone;

        @Schema(description = "Time zone fset in minutes")
        private Integer timezone_offset;
    }

    @Getter
    @Setter
    public static class Websocket {
        @Schema(description = "WebSocketServiceParserAddress")
        private String url;
        @Schema(description = "WebSocket authentication token")
        private String token;
    }

    @Getter
    @Setter
    public static class MQTT {
        @Schema(description = "MQTT configuration endpoint")
        private String endpoint;
        @Schema(description = "MQTT client unique identifier")
        private String client_id;
        @Schema(description = "MQTT authentication username")
        private String username;
        @Schema(description = "MQTT authentication password")
        private String password;
        @Schema(description = "ESP32 publish message topic")
        private String publish_topic;
        @Schema(description = "ESP32 subscribe message topic")
        private String subscribe_topic;
    }
}
