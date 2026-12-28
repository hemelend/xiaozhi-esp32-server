package xiaozhi.modules.knowledge.dto.dataset;

import lombok.*;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.*;

/**
 * Knowledge base management aggregation DTO
 * <p>
 * Packaging class,Include all requests from the knowledge base module/Static internal class definition for responding objects.
 * </p>
 */
@Schema(description = "Knowledge baseManagementAggregate DTO")
@JsonIgnoreProperties(ignoreUnknown = true)
public class DatasetDTO {

    // ========== Common internal category ==========

    /**
     * Parser Configuration
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "ParseParserConfiguration")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ParserConfig implements Serializable {

        @Schema(description = "Chunking token count", example = "128")
        @JsonProperty("chunk_token_num")
        private Integer chunkTokenNum;

        @Schema(description = "Separator", example = "\\n!?;.;!?")
        private String delimiter;

        @Schema(description = "Layout recognitionModel: DeepDOC / Simple", example = "DeepDOC")
        @JsonProperty("layout_recognize")
        private String layoutRecognize;

        @Schema(description = "WhetherWill Excel Turn as  HTML", example = "false")
        private Boolean html4excel;

        @Schema(description = "AutomaticGeneratekeywordkeywordcount (0 TableIcondisabled)", example = "0")
        @JsonProperty("auto_keywordwords")
        private Integer autoKeywords;

        @Schema(description = "AutomaticGenerateQuestionscount (0 TableIcondisabled)", example = "0")
        @JsonProperty("auto_questions")
        private Integer autoQuestions;
    }

    // ========== Category of request ==========

    /**
     * Request to create a knowledge base (Map Interface 1: create)
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "CreateKnowledge baseRequest")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CreateReq implements Serializable {

        @NotBlank(message = "Knowledge base nameCannot be empty")
        @Schema(description = "Knowledge base name", requiredMode = Schema.RequiredMode.REQUIRED, example = "my_dataset")
        private String name;

        @Schema(description = "Knowledge baseAvatar (Base64 Code)", example = "")
        private String avatar;

        @Schema(description = "Knowledge baseDescription", example = "used to Storage productsDocument")
        private String description;

        @Schema(description = "EmbeddingModel name", example = "BAAI/bge-large-zh-v1.5")
        @JsonProperty("embedding_model")
        private String embeddingModel;

        @Schema(description = "PermissionSet: me / team", example = "me")
        private String permission;

        @Schema(description = "Chunking method: naive / manual / qa / table / paper / book / laws / presentation / picture / one / knowledge_graph / email", example = "naive")
        @JsonProperty("chunk_method")
        private String chunkMethod;

        @Schema(description = "ParseParserConfiguration")
        @JsonProperty("parser_config")
        private ParserConfig parserConfig;
    }

    /**
     * Update knowledge base request (Map Interface 4: update)
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "UpdateKnowledge baseRequest")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class UpdateReq implements Serializable {

        @Schema(description = "Knowledge base name", example = "updated_dataset")
        private String name;

        @Schema(description = "Knowledge baseAvatar (Base64 Code)", example = "")
        private String avatar;

        @Schema(description = "Knowledge baseDescription", example = "UpdateBack  Description")
        private String description;

        @Schema(description = "PermissionSet: me / team", example = "team")
        private String permission;

        @Schema(description = "EmbeddingModel name", example = "BAAI/bge-large-zh-v1.5")
        @JsonProperty("embedding_model")
        private String embeddingModel;

        @Schema(description = "Chunking method: naive / manual / qa / table / paper / book / laws / presentation / picture / one / knowledge_graph / email", example = "naive")
        @JsonProperty("chunk_method")
        private String chunkMethod;

        @Schema(description = "ParseParserConfiguration")
        @JsonProperty("parser_config")
        private ParserConfig parserConfig;

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(description = "PageRank Weight (0-100)", example = "50")
        private Integer pagerank;
    }

    /**
     * Query Knowledge Bank List Request (Map Interface 3: list_datasets)
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "QueryKnowledge baselistRequest")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ListReq implements Serializable {

        @Schema(description = "Page number (from 1 Start)", example = "1")
        private Integer page;

        @Schema(description = "Per pagecount", example = "30")
        @JsonProperty("page_size")
        private Integer pageSize;

        @Schema(description = "Sort field: create_time / update_time", example = "create_time")
        private String orderby;

        @Schema(description = "WhetherDescending", example = "true")
        private Boolean desc;

        @Schema(description = "PressnameFilter (Blurmatch)", example = "my_dataset")
        private String name;

        @Schema(description = "PressKnowledge base ID Filter", example = "abc123")
        private String id;
    }

    /**
     * Batch removal of knowledge base requests (Map Interface 2: delete)
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Batch deleteKnowledge baseRequest")
    public static class BatchIdReq implements Serializable {

        @NotNull(message = "Knowledge base ID listCannot be empty")
        @Size(min = 1, message = "At least.RequiredOne.Knowledge base ID")
        @Schema(description = "Knowledge base ID list", requiredMode = Schema.RequiredMode.REQUIRED, example = "[\"id1\", \"id2\"]")
        private List<String> ids;
    }

    /**
     * Run GraphRAG Request
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Running GraphRAG Request")
    public static class RunGraphRagReq implements Serializable {

        @Schema(description = "EntitiesTypelist", example = "[\"person\", \"organization\"]")
        @JsonProperty("entity_types")
        private List<String> entityTypes;

        @Schema(description = "BuildMethod: light / fast / full", example = "light")
        private String method;
    }

    /**
     * Run RAPTOR Request
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Running RAPTOR Request")
    public static class RunRaptorReq implements Serializable {

        @Schema(description = "MaximumClustercount", example = "64")
        @JsonProperty("max_cluster")
        private Integer maxCluster;

        @Schema(description = "CustomHintkeyword", example = "PleaseSummaryBelowContent...")
        private String prompt;
    }

    /**
     * Steppe ID Response VO (Map Interface 7/8: run_graphrag/run_raptor)
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Asynchronous task ID Response")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TaskIdVO implements Serializable {

        @Schema(description = "GraphRAG Tasks ID", example = "task_uuid_12345678")
        @JsonProperty("graphrag_task_id")
        private String graphragTaskId;

        @Schema(description = "RAPTOR Tasks ID", example = "task_uuid_87654321")
        @JsonProperty("raptor_task_id")
        private String raptorTaskId;
    }

    // ========== Response class ==========

    /**
     * Knowledge base details VO (Map Interface 1/3 Return data entry)
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Knowledge baseDetails VO")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class InfoVO implements Serializable {

        @Schema(description = "Knowledge base ID", example = "abc123")
        private String id;

        @Schema(description = "Knowledge base name", example = "my_dataset")
        private String name;

        @Schema(description = "Knowledge baseAvatar (Base64 Code)", example = "")
        private String avatar;

        @Schema(description = "Tenant ID", example = "tenant_001")
        @JsonProperty("tenant_id")
        private String tenantId;

        @Schema(description = "Knowledge baseDescription", example = "used to Storage productsDocument")
        private String description;

        @Schema(description = "EmbeddingModel name", example = "BAAI/bge-large-zh-v1.5")
        @JsonProperty("embedding_model")
        private String embeddingModel;

        @Schema(description = "PermissionSet: me / team", example = "me")
        private String permission;

        @Schema(description = "Chunking method", example = "naive")
        @JsonProperty("chunk_method")
        private String chunkMethod;

        @Schema(description = "ParseParserConfiguration")
        @JsonProperty("parser_config")
        private ParserConfig parserConfig;

        @Schema(description = "ChunkingTotalcount", example = "1024")
        @JsonProperty("chunk_count")
        private Long chunkCount;

        @Schema(description = "DocumentTotalcount", example = "50")
        @JsonProperty("document_count")
        private Long documentCount;

        @Schema(description = "Created at (Timestamp)", example = "1700000000000")
        @JsonProperty("create_time")
        private Long createTime;

        @Schema(description = "Updated at (Timestamp)", example = "1700000001000")
        @JsonProperty("update_time")
        private Long updateTime;

        @Schema(description = "Total token count", example = "102400")
        @JsonProperty("token_num")
        private Long tokenNum;

        @Schema(description = "CreateDate (Format: yyyy-MM-dd HH:mm:ss)")
        @JsonProperty("create_date")
        private String createDate;

        @Schema(description = "Finally.UpdateDate (Format: yyyy-MM-dd HH:mm:ss)")
        @JsonProperty("update_date")
        private String updateDate;
    }

    /**
     * Batch Operations Response VO
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "BatchOperationResponse VO")
    public static class BatchOperationVO implements Serializable {

        @Schema(description = "SuccessOperationcount", example = "5")
        @JsonProperty("success_count")
        private Integer successCount;

        @Schema(description = "Errorlist")
        private List<Object> errors;
    }

    // ========== Knowledge mapping relevance ==========

    /**
     * Knowledge mapping data VO (Map Interface 5: knowledge_graph)
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Knowledge MappingData VO")
    public static class GraphVO implements Serializable {

        @Schema(description = "Spectrum Nodeslist")
        private List<Node> nodes;

        @Schema(description = "Page Edgelist")
        private List<Edge> edges;

        @Schema(description = "Thinking GuideData")
        @JsonProperty("mind_map")
        private Map<String, Object> mindMap;

        /**
         * Spectrum Nodes
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @Builder
        @Schema(description = "Spectrum Nodes")
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Node implements Serializable {

            @Schema(description = "Nodes ID", example = "node_001")
            private String id;

            @Schema(description = "NodesTag", example = "Products")
            private String label;

            @Schema(description = "PageRank Value", example = "0.85")
            private Double pagerank;

            @Schema(description = "Node Colour", example = "#FF5733")
            private String color;

            @Schema(description = "NodesImage URL", example = "https://example.com/icon.png")
            private String img;
        }

        /**
         * Page Edge
         */
        @Data
        @NoArgsConstructor
        @AllArgsConstructor
        @Builder
        @Schema(description = "Page Edge")
        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Edge implements Serializable {

            @Schema(description = "Source Node ID", example = "node_001")
            private String source;

            @Schema(description = "targetNodes ID", example = "node_002")
            private String target;

            @Schema(description = "SideWeight", example = "0.75")
            private Double weight;

            @Schema(description = "SideTag (YesDescription)", example = "belong at ")
            private String label;
        }
    }

    // ========== Stepback mission tracking (GraphRAG/RAPTOR) ==========

    /**
     * Stepback mission tracking VO (Map Interface 9/10: Mission Return)
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Asynchronous taskTracking VO")
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TaskTraceVO implements Serializable {

        @Schema(description = "Tasks ID", example = "task_001")
        private String id;

        @Schema(description = "Document ID", example = "doc_001")
        @JsonProperty("doc_id")
        private String docId;

        @Schema(description = "StartPage number", example = "1")
        @JsonProperty("from_page")
        private Integer fromPage;

        @Schema(description = "EndPage number", example = "10")
        @JsonProperty("to_page")
        private Integer toPage;

        @Schema(description = "ProgressPercentage (0.0 - 1.0)", example = "0.75")
        private Double progress;

        @Schema(description = "ProgressMessage", example = "In progressHandle the first 5 Page...")
        @JsonProperty("progress_msg")
        private String progressMsg;

        @Schema(description = "Created at (Timestamp)", example = "1700000000000")
        @JsonProperty("create_time")
        private Long createTime;

        @Schema(description = "Updated at (Timestamp)", example = "1700000001000")
        @JsonProperty("update_time")
        private Long updateTime;
    }
}
