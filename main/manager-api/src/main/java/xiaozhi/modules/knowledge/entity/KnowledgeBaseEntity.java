package xiaozhi.modules.knowledge.entity;

import java.util.Date;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@TableName(value = "ai_rag_dataset", autoResultMap = true)
@Schema(description = "Knowledge baseKnowledge baseTable")
public class KnowledgeBaseEntity {

    @TableId(type = IdType.ASSIGN_UUID)
    @Schema(description = "Unique identifier")
    private String id;

    @Schema(description = "Knowledge baseID")
    private String datasetId;

//    @Deprecated
    @Schema(description = "RAGModel configurationID (ConnectionRAGFlow  credential pointer)")
    private String ragModelId;

    @Schema(description = "TenantID")
    private String tenantId;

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

    @Schema(description = "DocumentTotalcount")
    private Long documentCount;

    @Schema(description = "Totaltokencount")
    private Long tokenNum;

    @Schema(description = "Status(0:disabled 1:Enable)")
    private Integer status;

    @Schema(description = "Created by")
    @TableField(fill = FieldFill.INSERT)
    private Long creator;

    @Schema(description = "Created at")
    @TableField(fill = FieldFill.INSERT)
    private Date createdAt;

    @Schema(description = "Updated by")
    @TableField(fill = FieldFill.UPDATE)
    private Long updater;

    @Schema(description = "Updated at")
    @TableField(fill = FieldFill.UPDATE)
    private Date updatedAt;
}
