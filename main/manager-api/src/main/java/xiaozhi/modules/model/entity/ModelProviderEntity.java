package xiaozhi.modules.model.entity;

import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@TableName("ai_model_provider")
@Schema(description = "Model provider table")
public class ModelProviderEntity {

    @TableId(type = IdType.ASSIGN_UUID)
    @Schema(description = "Primary keyword")
    private String id;

    @Schema(description = "Model type(Memory/ASR/VAD/LLM/TTS)")
    private String modelType;

    @Schema(description = "Provider typesuch as openai,")
    private String providerCode;

    @Schema(description = "Providername")
    private String name;

    @Schema(description = "ProviderFieldlist(JSONFormat)")
    private String fields;

    @Schema(description = "Sort")
    private Integer sort;

    @Schema(description = "Created by")
    private Long creator;

    @Schema(description = "Created at")
    private Date createDate;

    @Schema(description = "Updated by")
    private Long updater;

    @Schema(description = "Updated at")
    private Date updateDate;
}
