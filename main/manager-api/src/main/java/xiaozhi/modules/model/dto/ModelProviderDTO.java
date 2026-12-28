package xiaozhi.modules.model.dto;

import java.io.Serializable;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import xiaozhi.common.validator.group.UpdateGroup;

@Data
@Schema(description = "Model provider/provider")
public class ModelProviderDTO implements Serializable {
    @Schema(description = "Primary keyword")
    @NotBlank(message = "idCannot be empty", groups = UpdateGroup.class)
    private String id;

    @Schema(description = "Model type(Memory/ASR/VAD/LLM/TTS)")
    @NotBlank(message = "modelTypeCannot be empty")
    private String modelType;

    @Schema(description = "Provider type")
    @NotBlank(message = "providerCodeCannot be empty")
    private String providerCode;

    @Schema(description = "Providername")
    @NotBlank(message = "nameCannot be empty")
    private String name;

    @Schema(description = "ProviderFieldlist(JSONFormat)")
    @TableField(typeHandler = JacksonTypeHandler.class)
    @NotBlank(message = "fields(JSONFormat)Cannot be empty")
    private String fields;

    @Schema(description = "Sort")
    @NotNull(message = "sortCannot be empty")
    private Integer sort;

    @Schema(description = "Updated by")
    @TableField(fill = FieldFill.UPDATE)
    private Long updater;

    @Schema(description = "Updated at")
    @TableField(fill = FieldFill.UPDATE)
    private Date updateDate;

    @Schema(description = "Created by")
    @TableField(fill = FieldFill.INSERT)
    private Long creator;

    @Schema(description = "Created at")
    @TableField(fill = FieldFill.INSERT)
    private Date createDate;
}
