package xiaozhi.modules.knowledge.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "Knowledge baseKnowledge base")
public class KnowledgeBaseDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "Unique identifier")
    private String id;

    @Schema(description = "Knowledge baseID")
    private String datasetId;

    @Schema(description = "RAGModel configurationID")
    private String ragModelId;

    @Schema(description = "Knowledge base name")
    private String name;

    @Schema(description = "Knowledge baseAvatar(Base64)")
    private String avatar;

    @Schema(description = "Knowledge baseDescription")
    private String description;

    @Schema(description = "EmbeddingModel name")
    private String embeddingModel;

    @Schema(description = "PermissionSet: me/team")
    private String permission;

    @Schema(description = "Chunking method")
    private String chunkMethod;

    @Schema(description = "ParseParserConfiguration(JSON String)")
    private String parserConfig;

    @Schema(description = "ChunkingTotalcount")
    private Long chunkCount;

    @Schema(description = "Totaltokencount")
    private Long tokenNum;

    @Schema(description = "Status(0:disabled 1:Enable)")
    private Integer status;

    @Schema(description = "Created by")
    private Long creator;

    @Schema(description = "Created at")
    private Date createdAt;

    @Schema(description = "Updated by")
    private Long updater;

    @Schema(description = "Updated at")
    private Date updatedAt;

    @Schema(description = "Documentcount")
    private Integer documentCount;

    @Schema(description = "ExceptionHint")
    private String errorMessage;
}
