package xiaozhi.modules.knowledge.dto.document;

import lombok.*;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;

/**
 * Retrieval and metadata management aggregation DTO
 */
@Schema(description = "Retrieval and MetadataDataManagementAggregate DTO")
@JsonIgnoreProperties(ignoreUnknown = true)
public class RetrievalDTO {

    /**
     * Document Fusion Information (VO)
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "DocumentAggregateInformation")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DocAggVO implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Document name")
        @JsonProperty("doc_name")
        private String docName;

        @Schema(description = "Document ID")
        @JsonProperty("doc_id")
        private String docId;

        @Schema(description = "count")
        private Integer count;
    }

    /**
     * Retrieval test request parameters
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "RetrievalTestRequestparameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TestReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Knowledge base ID list", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("dataset_ids")
        @NotEmpty(message = "Knowledge baseID listCannot be empty")
        private List<String> datasetIds;

        @Schema(description = "Document ID list (optional; limits the search scope)")
        @JsonProperty("document_ids")
        private List<String> documentIds;

        @Schema(description = "Search query", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Search queryCannot be empty")
        private String question;

        @Schema(description = "Page number (Default 1)")
        private Integer page;

        @Schema(description = "Per pagecount (Default 10)")
        @JsonProperty("page_size")
        private Integer pageSize;

        @Schema(description = "Similarity threshold (Default 0.2)")
        @JsonProperty("similarity_threshold")
        private Float similarityThreshold;

        @Schema(description = "VectorSimilarityWeight (Default 0.3)")
        @JsonProperty("vector_similarity_weight")
        private Float vectorSimilarityWeight;

        @Schema(description = "Backend Top K Chunk (Default 1024)")
        @JsonProperty("top_k")
        private Integer topK;

        @Schema(description = "Re-rankingModel ID")
        @JsonProperty("rerank_id")
        private String rerankId;

        @Schema(description = "Whether to highlight keywordwords")
        private Boolean highlight;

        @Schema(description = "Whether to enable keywordword retrieval")
        private Boolean keyword;

        @Schema(description = "Cross-language translation list (optional)")
        @JsonProperty("cross_languages")
        private List<String> crossLanguages;

        @Schema(description = "MetadataDatafilter conditions (JSON object)")
        @JsonProperty("metadata_condition")
        private Map<String, Object> metadataCondition;
    }

    /**
     * Search for hit results (VO)
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Search hitChunkDetails")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class HitVO implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Chunk ID", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @Schema(description = "ChunkContent", requiredMode = Schema.RequiredMode.REQUIRED)
        private String content;

        @Schema(description = "Belongs toDocument ID", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("document_id")
        private String documentId;

        @Schema(description = "Belongs toKnowledge base ID")
        @JsonProperty("dataset_id")
        private String datasetId;

        @Schema(description = "Document name")
        @JsonProperty("document_name")
        private String documentName;

        @Schema(description = "Document keywordwords")
        @JsonProperty("document_keywordword")
        private String documentKeyword;

        @Schema(description = "Combined similarity", requiredMode = Schema.RequiredMode.REQUIRED)
        private Float similarity;

        @Schema(description = "VectorSimilarity")
        @JsonProperty("vector_similarity")
        private Float vectorSimilarity;

        @Schema(description = "keyword similarity")
        @JsonProperty("term_similarity")
        private Float termSimilarity;

        @Schema(description = "index position")
        private Integer index;

        @Schema(description = "Highlighted content")
        private String highlight;

        @Schema(description = "Important keywordword list")
        @JsonProperty("important_keywordwords")
        private List<String> importantKeywords;

        @Schema(description = "Preset question list")
        private List<String> questions;

        @Schema(description = "Image ID")
        @JsonProperty("image_id")
        private String imageId;

        @Schema(description = "Position index (RAGFlowBackendnestedarray, such as [[start, end, filename]])")
        private Object positions;
    }

    /**
     * Summary of metadata of the knowledge base (VO)
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Knowledge baseMetadataDataSummaryInformation")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetaSummaryVO implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "DocumentTotalcount", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("total_doc_count")
        private Long totalDocCount;

        @Schema(description = "token Totalcount", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("total_token_count")
        private Long totalTokenCount;

        @Schema(description = "FileTypeDistribution (keyword: Fileextension, value: count)")
        @JsonProperty("file_type_distribution")
        private Map<String, Long> fileTypeDistribution;

        @Schema(description = "Document status distribution (keyword: status code, value: count)")
        @JsonProperty("status_distribution")
        private Map<String, Long> statusDistribution;

        @Schema(description = "Custom metadata statistics (keyword: field name, value: count/value)")
        @JsonProperty("custom_metadata")
        private Map<String, Object> customMetadata;
    }

    /**
     * Batch update metadata request parameters
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Batch metadata update request parameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetaBatchReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "filter: specifies the document range to update (defaults to all)")
        private Selector selector;

        @Schema(description = "Metadata entries to add or update")
        private List<UpdateItem> updates;

        @Schema(description = "Metadata keywords to delete")
        private List<DeleteItem> deletes;

        /**
         * Document Filter
         */
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @Schema(description = "Metadata update filter")
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Selector implements Serializable {
            private static final long serialVersionUID = 1L;

            @Schema(description = "Document ID list")
            @JsonProperty("document_ids")
            private List<String> documentIds;

            @Schema(description = "Metadata condition match (keyword: field name, value: matching value)")
            @JsonProperty("metadata_condition")
            private Map<String, Object> metadataCondition;
        }

        /**
         * Update
         */
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @Schema(description = "Metadata update item")
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class UpdateItem implements Serializable {
            private static final long serialVersionUID = 1L;

            @Schema(description = "Metadata keyword name", requiredMode = Schema.RequiredMode.REQUIRED)
            private String key;

            @Schema(description = "Metadata value", requiredMode = Schema.RequiredMode.REQUIRED)
            private Object value;
        }

        /**
         * Delete Entry
         */
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @Schema(description = "Metadata deletion item")
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class DeleteItem implements Serializable {
            private static final long serialVersionUID = 1L;

            @Schema(description = "Metadata keyword name to delete", requiredMode = Schema.RequiredMode.REQUIRED)
            private String key;
        }
    }

    /**
     * Recall test results coming together. Response
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Retrieval testResultAggregateResponse")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResultVO implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Search hit  Chunklist")
        private List<HitVO> chunks;

        @Schema(description = "DocumentDistributionStatistics")
        @JsonProperty("doc_aggs")
        private List<DocAggVO> docAggs;

        @Schema(description = "TotalmatchesRecordcount")
        private Long total;
    }
}
