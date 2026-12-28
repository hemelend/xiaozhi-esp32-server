package xiaozhi.modules.timbre.entity;

import java.util.Date;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Sound Table Entity Category
 *
 * @author zjy
 * @since 2025-3-21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("ai_tts_voice")
@Schema(description = "VoiceInformation")
public class TimbreEntity {

    @Schema(description = "id")
    private String id;

    @Schema(description = "Language")
    private String languages;

    @Schema(description = "Voice name")
    private String name;

    @Schema(description = "Remarks")
    private String remark;

    @Schema(description = "ReferenceAudioPath")
    private String referenceAudio;

    @Schema(description = "ReferenceText")
    private String referenceText;

    @Schema(description = "Sort")
    @TableField(updateStrategy = FieldStrategy.NOT_NULL)
    private Long sort;

    @Schema(description = "Corresponding TTS ModelPrimary keyword")
    private String ttsModelId;

    @Schema(description = "VoiceCode")
    private String ttsVoice;

    @Schema(description = "AudioPlayback address")
    private String voiceDemo;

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
