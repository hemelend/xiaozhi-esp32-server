package xiaozhi.modules.knowledge.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@Schema(description = "Knowledge baseDocument")
@JsonIgnoreProperties(ignoreUnknown = true)
public class KnowledgeFilesDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    @Schema(description = "Unique identifier")
    private String id;

    @Schema(description = "DocumentID")
    private String documentId;

    @Schema(description = "Knowledge baseID")
    private String datasetId;

    @Schema(description = "Document name")
    private String name;

    @Schema(description = "DocumentType")
    private String fileType;

    @Schema(description = "File size(bytes)")
    private Long fileSize;

    @Schema(description = "FilePath")
    private String filePath;

    @Schema(description = "ParseProgress (0.0 ~ 1.0)")
    private Double progress;

    @Schema(description = "Thumbnail (Base64  or  URL)")
    private String thumbnail;

    @Schema(description = "ParseDuration (unit: seconds)")
    private Double processDuration;

    @Schema(description = "source type (local, s3, url etc.)")
    private String sourceType;

    @Schema(description = "MetadataDataField (Map Format)")
    private Map<String, Object> metaFields;

    @Schema(description = "Chunking method")
    private String chunkMethod;

    @Schema(description = "ParseParserConfiguration")
    private Map<String, Object> parserConfig;

    @Schema(description = "CanuseStatus (1: Enable/Normal, 0: disabled/Expired)")
    private String status;

    @Schema(description = "RunningStatus (UNSTART/RUNNING/CANCEL/DONE/FAIL)")
    private String run;

    @Schema(description = "Created by")
    private Long creator;

    @Schema(description = "Created at")
    private Date createdAt;

    @Schema(description = "Updated by")
    private Long updater;

    @Schema(description = "Updated at")
    private Date updatedAt;

    @Schema(description = "Chunkingcount")
    private Integer chunkCount;

    @Schema(description = "tokencount")
    private Long tokenCount;

    @Schema(description = "ParseErrorInformation")
    private String error;

    // Document resolution status constant definition
    private static final Integer STATUS_UNSTART = 0;
    private static final Integer STATUS_RUNNING = 1;
    private static final Integer STATUS_CANCEL = 2;
    private static final Integer STATUS_DONE = 3;
    private static final Integer STATUS_FAIL = 4;

    /**
     * Get Document Parsing Status Code(Based onrunField Conversion)
     */
    public Integer getParseStatusCode() {
        if (run == null) {
            return STATUS_UNSTART;
        }

        // RAGFlowBased onrunField values are directly mapped to the corresponding state Code
        switch (run.toUpperCase()) {
            case "RUNNING":
                return STATUS_RUNNING;
            case "CANCEL":
                return STATUS_CANCEL;
            case "DONE":
                return STATUS_DONE;
            case "FAIL":
                return STATUS_FAIL;
            case "UNSTART":
            default:
                return STATUS_UNSTART;
        }
    }

}
