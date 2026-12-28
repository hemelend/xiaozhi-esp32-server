package xiaozhi.modules.device.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

@Setter
@Getter
@Schema(description = "Device firmware information report request")
public class DeviceReportReqDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    // region Entity Properties
    @Schema(description = "Board firmware version")
    private Integer version;

    @Schema(description = "Flash size (bytes)")
    @JsonProperty("flash_size")
    private Integer flashSize;

    @Schema(description = "Minimum free heap memory (bytes)")
    @JsonProperty("minimum_free_heap_size")
    private Integer minimumFreeHeapSize;

    @Schema(description = "Device MAC Address")
    @JsonProperty("mac_address")
    private String macAddress;

    @Schema(description = "DeviceUnique identifier UUID")
    private String uuid;

    @Schema(description = "Chip model name")
    @JsonProperty("chip_model_name")
    private String chipModelName;

    @Schema(description = "Detailed chip information")
    @JsonProperty("chip_info")
    private ChipInfo chipInfo;

    @Schema(description = "Application information")
    private Application application;

    @Schema(description = "Partition table")
    @JsonProperty("partition_table")
    private List<Partition> partitionTable;

    @Schema(description = "Currently running OTA partition information")
    private OtaInfo ota;

    @Schema(description = "Board configuration information")
    private BoardInfo board;

    // endregion

    @Getter
    @Setter
    @Schema(description = "Chip information")
    public static class ChipInfo {
        @Schema(description = "Chip model code")
        private Integer model;

        @Schema(description = "Core count")
        private Integer cores;

        @Schema(description = "Hardware revision")
        private Integer revision;

        @Schema(description = "Chip feature flags")
        private Integer features;
    }

    @Getter
    @Setter
    @Schema(description = "Compile BoardInformation")
    public static class Application {
        @Schema(description = "name")
        private String name;

        @Schema(description = "ResponseuseVersion")
        private String version;

        @Schema(description = "CompileTime(UTC ISOFormat)")
        @JsonProperty("compile_time")
        private String compileTime;

        @Schema(description = "ESP-IDF Version")
        @JsonProperty("idf_version")
        private String idfVersion;

        @Schema(description = "ELF File SHA256 Validation")
        @JsonProperty("elf_sha256")
        private String elfSha256;
    }

    @Getter
    @Setter
    @Schema(description = "DivisionInformation")
    public static class Partition {
        @Schema(description = "DivisionTagFirst Name")
        private String label;

        @Schema(description = "DivisionType")
        private Integer type;

        @Schema(description = "SonType")
        private Integer subtype;

        @Schema(description = "StartAddress")
        private Integer address;

        @Schema(description = "DivisionSize")
        private Integer size;
    }

    @Getter
    @Setter
    @Schema(description = "OTAInformation")
    public static class OtaInfo {
        @Schema(description = "CurrentOTATag")
        private String label;
    }

    @Getter
    @Setter
    @Schema(description = "BoardConnection and NetworkInformation")
    public static class BoardInfo {
        @Schema(description = "BoardType")
        private String type;

        @Schema(description = "Connection   Wi-Fi SSID")
        private String ssid;

        @Schema(description = "Wi-Fi Signal intensity(RSSI)")
        private Integer rssi;

        @Schema(description = "Wi-Fi channel")
        private Integer channel;

        @Schema(description = "IP Address")
        private String ip;

        @Schema(description = "MAC Address")
        private String mac;
    }
}
