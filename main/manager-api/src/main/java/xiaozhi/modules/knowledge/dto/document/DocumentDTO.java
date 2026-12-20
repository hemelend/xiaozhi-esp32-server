package xiaozhi.modules.knowledge.dto.document;

import lombok.*;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;

/**
 * Document Management Aggregation DTO
 */
@Schema(description = "DocumentManagementAggregate DTO")
@JsonIgnoreProperties(ignoreUnknown = true)
public class DocumentDTO {

    /**
     * Request parameters for uploading documents
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "UploadDocumentRequestparameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class UploadReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Knowledge base ID (MustspecifyOwner)", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("dataset_id")
        @NotBlank(message = "Knowledge baseIDCannot be empty")
        private String datasetId;

        @Schema(description = "File name (if specified, overrides the original file name)")
        private String name;

        @Schema(description = "Chunking method")
        @JsonProperty("chunk_method")
        private DocumentDTO.InfoVO.ChunkMethod chunkMethod;

        @Schema(description = "ParseparametersConfiguration")
        @JsonProperty("parser_config")
        private DocumentDTO.InfoVO.ParserConfig parserConfig;

        @Schema(description = "Virtual folder path (defaults to /)")
        @JsonProperty("parent_path")
        private String parentPath;

        @Schema(description = "MetadataDataField")
        @JsonProperty("meta")
        private Map<String, Object> metaFields;

        @Schema(description = "File binary stream (supports PDF, DOCX, TXT, MD, and other formats)", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "Upload fileCannot be empty")
        private org.springframework.web.multipart.MultipartFile file;
    }

    /**
     * Update document request parameters
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "UpdateDocumentRequestparameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class UpdateReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "New document name (must include the file extension and cannot change the original type)")
        private String name;

        @Schema(description = "Enabled status (true: enabled; false: disabled and excluded from retrieval)")
        private Boolean enabled;

        @Schema(description = "New parsing method (updating this resets parsing status)")
        @JsonProperty("chunk_method")
        private InfoVO.ChunkMethod chunkMethod;

        @Schema(description = "Detailed parser configuration (must match the chunking method)")
        @JsonProperty("parser_config")
        private InfoVO.ParserConfig parserConfig;
    }

    /**
     * Get Document List Request Parameters
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Get document listRequestparameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ListReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Page number (Default: 1)")
        private Integer page;

        @Schema(description = "Per pagecount (Default: 30)")
        @JsonProperty("page_size")
        private Integer pageSize;

        @Schema(description = "Sort field (options: create_time, name, size; default: create_time)")
        private String orderby;

        @Schema(description = "Whether to sort in descending order (true: newest/largest first; false: oldest/smallest first; default: true)")
        private Boolean desc;

        @Schema(description = "Exact match: document ID")
        private String id;

        @Schema(description = "Exact match: complete document name (including extension)")
        private String name;

        @Schema(description = "Fuzzy search: document name keywords")
        private String keywords;

        @Schema(description = "Filter: file-extension list (for example ['pdf', 'docx'])")
        private List<String> suffix;

        @Schema(description = "Filter: running-status list")
        private List<InfoVO.RunStatus> run;

        @Schema(description = "Filter: start created-at timestamp (milliseconds)")
        @JsonProperty("create_time_from")
        private Long createTimeFrom;

        @Schema(description = "Filter: end created-at timestamp (milliseconds)")
        @JsonProperty("create_time_to")
        private Long createTimeTo;
    }

    /**
     * Batch document operation request parameters (For deletion,Parsing etc.)
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Batch document-operation request parameters")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class BatchIdReq implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Document ID list", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("ids") // For compatibility.,We could consider support. document_ids,But it's called here. ids
        @JsonAlias("document_ids")
        @NotEmpty(message = "DocumentID listCannot be empty")
        private List<String> ids;
    }

    /**
     * Knowledge base document information VO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Knowledge baseDocumentInformation")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InfoVO implements Serializable {
        private static final long serialVersionUID = 1L;

        @Schema(description = "Document ID (Unique identifier)", requiredMode = Schema.RequiredMode.REQUIRED)
        private String id;

        @Schema(description = "DocumentThumbnail URL (Base64  or  Link)")
        private String thumbnail;

        @Schema(description = "Belongs toKnowledge base ID", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("dataset_id")
        private String datasetId;

        @Schema(description = "Document parsing method (determines how the document is chunked)")
        @JsonProperty("chunk_method")
        private ChunkMethod chunkMethod;

        @Schema(description = "Associated with   ETL Pipeline ID (such asHas)")
        @JsonProperty("pipeline_id")
        private String pipelineId;

        @Schema(description = "Detailed document parser configuration")
        @JsonProperty("parser_config")
        private ParserConfig parserConfig;

        @Schema(description = "source type (such as local, s3, url etc.)")
        @JsonProperty("source_type")
        private String sourceType;

        @Schema(description = "DocumentFileType (such as pdf, docx, txt)", requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @Schema(description = "Created byUser ID")
        @JsonProperty("created_by")
        private String createdBy;

        @Schema(description = "Document name (containsextension)", requiredMode = Schema.RequiredMode.REQUIRED)
        private String name;

        @Schema(description = "File storage path or location identifier")
        private String location;

        @Schema(description = "File size (unit: Bytes)")
        private Long size;

        @Schema(description = "Total token count (calculated after parsing)")
        @JsonProperty("token_count")
        private Long tokenCount;

        @Schema(description = "contains  Chunk (Chunk) Totalcount")
        @JsonProperty("chunk_count")
        private Long chunkCount;

        @Schema(description = "Parsing progress (0.0 to 1.0; 1.0 indicates complete)")
        private Double progress;

        @Schema(description = "CurrentProgressDescription or ErrorInformation")
        @JsonProperty("progress_msg")
        private String progressMsg;

        @Schema(description = "Processing start timestamp (RAGFlow RFC1123 format)")
        @JsonProperty("process_begin_at")
        private String processBeginAt;

        @Schema(description = "Total processing duration (seconds)")
        @JsonProperty("process_duration")
        private Double processDuration;

        @Schema(description = "Custom metadata fields (key-value pairs)")
        @JsonProperty("meta_fields")
        private Map<String, Object> metaFields;

        @Schema(description = "File extension name (without a dot)")
        private String suffix;

        @Schema(description = "Document parsingRunningStatus")
        private RunStatus run;

        @Schema(description = "DocumentCanuseStatus (1: Enable/Normal, 0: disabled/Expired)", requiredMode = Schema.RequiredMode.REQUIRED)
        private String status;

        @Schema(description = "Created-at timestamp (milliseconds)", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("create_time")
        private Long createTime;

        @Schema(description = "CreateDate (RAGFlowBackendRFC1123Format)")
        @JsonProperty("create_date")
        private String createDate;

        @Schema(description = "Finally.Updated at (Timestamp, milligramseconds)")
        @JsonProperty("update_time")
        private Long updateTime;

        @Schema(description = "Finally.UpdateDate (RAGFlowBackendRFC1123Format)")
        @JsonProperty("update_date")
        private String updateDate;

        /**
         * Method count (ChunkMethod)
         */
        public enum ChunkMethod {
            @Schema(description = "Allusemode: Simused to Mostly.countPureText or MixedDocument")
            @JsonProperty("naive")
            NAIVE,
            @Schema(description = "Manualmode: AllowUserManualEditChunk")
            @JsonProperty("manual")
            MANUAL,
            @Schema(description = "Questions and answersmode: Specialized optimization Q&A Format  Document")
            @JsonProperty("qa")
            QA,
            @Schema(description = "TableGrillmode: Specialized optimization Excel  or  CSV etc.TableGrillData")
            @JsonProperty("table")
            TABLE,
            @Schema(description = "Papersmode: Optimizing the layout of academic papers")
            @JsonProperty("paper")
            PAPER,
            @Schema(description = "Booksmode: Book chapter structure optimization")
            @JsonProperty("book")
            BOOK,
            @Schema(description = "Laws and regulationsmode: For the lawentryText structure optimization")
            @JsonProperty("laws")
            LAWS,
            @Schema(description = "Presentationmode: Targeted PPT etc.PresentationFileOptimization")
            @JsonProperty("presentation")
            PRESENTATION,
            @Schema(description = "Imagemode: TargetedImageContentConduct OCR  and Description")
            @JsonProperty("picture")
            PICTURE,
            @Schema(description = "Overallmode: The wholeDocumentDo it. as One.Chunk")
            @JsonProperty("one")
            ONE,
            @Schema(description = "Knowledge Mappingmode: The extracting entity is the build profile")
            @JsonProperty("knowledge_graph")
            KNOWLEDGE_GRAPH,
            @Schema(description = "Emailmode: TargetedEmailFormatOptimization")
            @JsonProperty("email")
            EMAIL;
        }

        /**
         * Run Status Count (RunStatus)
         */
        public enum RunStatus {
            @Schema(description = "NotStart: etc.Wait.ParseLine")
            @JsonProperty("UNSTART")
            UNSTART,
            @Schema(description = "In progress: In progressParse or index")
            @JsonProperty("RUNNING")
            RUNNING,
            @Schema(description = "AlreadyCancel: UserManualCancel")
            @JsonProperty("CANCEL")
            CANCEL,
            @Schema(description = "AlreadyComplete: ParseSuccess")
            @JsonProperty("DONE")
            DONE,
            @Schema(description = "Failed: ParseError in process")
            @JsonProperty("FAIL")
            FAIL;
        }

        /**
         * Layout recognition model count
         */
        public enum LayoutRecognize {
            @Schema(description = "DepthDocumentUnderstood.Model: Fits to complex layout")
            @JsonProperty("DeepDOC")
            DeepDOC,
            @Schema(description = "SimpleruleModel: Fit for purityText")
            @JsonProperty("Simple")
            Simple;
        }

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        @Schema(description = "Document parsingParserparametersConfiguration")
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class ParserConfig implements Serializable {
            private static final long serialVersionUID = 1L;

            @Schema(description = "ChunkMaximum token count (Recommended value: 512, 1024, 2048)")
            @JsonProperty("chunk_token_num")
            private Integer chunkTokenNum;

            @Schema(description = "SubparagraphSeparator (SupportsConversion, such as \\n)")
            private String delimiter;

            @Schema(description = "Layout recognitionModel (DeepDOC/Simple)")
            @JsonProperty("layout_recognize")
            private LayoutRecognize layoutRecognize;

            @Schema(description = "WhetherWill Excel Convert as  HTML TableGrill")
            @JsonProperty("html4excel")
            private Boolean html4excel;

            @Schema(description = "AutomaticRippingkeywordkeywordcount (0 TableIconNotRipping)")
            @JsonProperty("auto_keywordwords")
            private Integer autoKeywords;

            @Schema(description = "AutomaticGenerateQuestionscount (0 TableIconNotGenerate)")
            @JsonProperty("auto_questions")
            private Integer autoQuestions;

            @Schema(description = "AutomaticGenerateTagcount")
            @JsonProperty("topn_tags")
            private Integer topnTags;

            @Schema(description = "RAPTOR AdvancedindexConfiguration")
            private RaptorConfig raptor;

            @Schema(description = "GraphRAG Knowledge MappingConfiguration")
            @JsonProperty("graphrag")
            private GraphRagConfig graphRag;

            @Data
            @Builder
            @NoArgsConstructor
            @AllArgsConstructor
            @Schema(description = "RAPTOR (RecursiveSummaryindex) Configuration")
            @JsonIgnoreProperties(ignoreUnknown = true)
            public static class RaptorConfig implements Serializable {
                private static final long serialVersionUID = 1L;
                @Schema(description = "WhetherEnable RAPTOR index")
                @JsonProperty("use_raptor")
                private Boolean useRaptor;
            }

            @Data
            @Builder
            @NoArgsConstructor
            @AllArgsConstructor
            @Schema(description = "GraphRAG (FigureenhancedRetrieval) Configuration")
            @JsonIgnoreProperties(ignoreUnknown = true)
            public static class GraphRagConfig implements Serializable {
                private static final long serialVersionUID = 1L;
                @Schema(description = "WhetherEnable GraphRAG index")
                @JsonProperty("use_graphrag")
                private Boolean useGraphRag;
            }
        }
    }
}
