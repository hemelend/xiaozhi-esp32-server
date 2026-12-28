package xiaozhi.modules.knowledge.entity;

import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Document Table (Shadow DB for RAGFlow Documents)
 * Corresponding Table Name: ai_knowledge_document
 */
@Data
@TableName(value = "ai_rag_knowledge_document", autoResultMap = true)
@Schema(description = "Knowledge baseDocumentTable")
public class DocumentEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_UUID)
    @Schema(description = "LocalUniqueID")
    private String id;

    @Schema(description = "Knowledge baseID (Associated with ai_rag_dataset.dataset_id)")
    private String datasetId;

    @Schema(description = "RAGFlowDocumentID (RemoteID)")
    private String documentId;

    @Schema(description = "Document name")
    private String name;

    @Schema(description = "File size(Bytes)")
    private Long size;

    @Schema(description = "FileType(pdf/doc/txtetc.)")
    private String type;

    @Schema(description = "Chunking method")
    private String chunkMethod;

    @Schema(description = "ParseConfiguration(JSON String)")
    private String parserConfig;

    @Schema(description = "CanuseStatus (1: Enable/Normal, 0: disabled/Expired)")
    private String status;

    @Schema(description = "RunningStatus (UNSTART/RUNNING/CANCEL/DONE/FAIL)")
    private String run;

    @Schema(description = "ParseProgress (0.0 ~ 1.0)")
    private Double progress;

    @Schema(description = "Thumbnail (Base64  or  URL)")
    private String thumbnail;

    @Schema(description = "ParseDuration (unit: seconds)")
    private Double processDuration;

    @Schema(description = "CustomMetadataData (JSON Format)")
    private String metaFields;

    @Schema(description = "source type (local, s3, url etc.)")
    private String sourceType;

    @Schema(description = "ParseErrorInformation")
    private String error;

    @Schema(description = "Chunkingcount")
    private Integer chunkCount;

    @Schema(description = "tokencount")
    private Long tokenCount;

    @Schema(description = "WhetherEnable (0:disabled 1:Enable)")
    private Integer enabled;

    @Schema(description = "Created by")
    @TableField(fill = FieldFill.INSERT)
    private Long creator;

    @Schema(description = "Created at")
    @TableField(fill = FieldFill.INSERT)
    private Date createdAt;

    @Schema(description = "Updated at")
    @TableField(fill = FieldFill.UPDATE)
    private Date updatedAt;

    @Schema(description = "Latest syncTime")
    private Date lastSyncAt;
}
