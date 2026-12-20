package xiaozhi.modules.knowledge.dto.document;

import lombok.*;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;

/**
 * Slice Management Aggregation DTO
 */
@Schema(description = "ChunkManagementAggregate DTO")
@JsonIgnoreProperties(ignoreUnknown = true)
public class ChunkDTO {

    /**
     * Add Slice Request Parameters
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "AddChunkRequestparameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AddReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "ChunkContent", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "ChunkContentCannot be empty")
        private String content;

        @Schema(description = "Importantkeywordkeywordlist")
        @JsonProperty("important_keywordwords")
        private List<String> importantKeywords;

        @Schema(description = "PresetQuestionslist")
        private List<String> questions;
    }

    /**
     * Update Slice Request Parameters
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "UpdateChunkRequestparameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class UpdateReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "New  ChunkContent")
        private String content;

        @Schema(description = "Updated keyword list (overrides the existing list)")
        @JsonProperty("important_keywordwords")
        private List<String> importantKeywords;

        @Schema(description = "Enable/disabled (true: Enable, false: disabled)")
        private Boolean available;
    }

    /**
     * Retrieving slice list request parameters
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "GetChunklistRequestparameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ListReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Page number (Default 1)")
        private Integer page;

        @Schema(description = "Per pagecount (Default 30)")
        @JsonProperty("page_size")
        private Integer pageSize;

        @Schema(description = "Searchkeywordkeyword (Full-textRetrieval)")
        private String keywords;

        @Schema(description = "ExactChunk ID")
        private String id;
    }

    /**
     * Batch removal of cut request parameters
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Batch deleteChunkRequestparameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RemoveReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Chunk ID list", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("chunk_ids")
        @NotEmpty(message = "ChunkID listCannot be empty")
        private List<String> chunkIds;
    }

    /**
     * Document Slice Information VO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "DocumentChunkInformation")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InfoVO implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Chunk ID (usually as  document_id + index)", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @Schema(description = "ChunkTextContent (Full-textRetrieval  primaryobject)", requiredMode = Schema.RequiredMode.REQUIRED)
        private String content;

        @Schema(description = "Belongs toDocument ID", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("document_id")
        private String documentId;

        @Schema(description = "Document name / keywordkeyword")
        @JsonProperty("docnm_kwd")
        private String docnmKwd;

        @Schema(description = "Importantkeywordkeywordlist (used to keywordkeywordenhancedRetrieval)")
        @JsonProperty("important_keywordwords")
        private List<String> importantKeywords;

        @Schema(description = "PresetQuestionslist (used to  Q&A modeenhanced)")
        private List<String> questions;

        @Schema(description = "Associated with  Image ID")
        @JsonProperty("image_id")
        private String imageId;

        @Schema(description = "Belongs toKnowledge base ID")
        @JsonProperty("dataset_id")
        private String datasetId;

        @Schema(description = "ChunkWhetherCanuse (true: participate and Retrieval, false: isdisabled)")
        private Boolean available;

        @Schema(description = "Chunk position-index list in the original text (RAGFlow nested array, such as [[start, end, filename]])")
        private List<List<Object>> positions;

        @Schema(description = "token ID list")
        @JsonProperty("token")
        private List<Integer> token;
    }

    /**
     * Split List Aggregation Response
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "ChunklistAggregateResponse")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ListVO implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "ChunkInformationlist")
        private List<InfoVO> chunks;

        @Schema(description = "Associated document details")
        private DocumentDTO.InfoVO doc;

        @Schema(description = "TotalRecordcount")
        private Long total;
    }
}
