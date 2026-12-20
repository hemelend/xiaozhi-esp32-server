package xiaozhi.modules.correctword.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "Replacement wordsStreamliningVO(DeviceAmbassadoruse)")
public class CorrectWordSimpleVO {

    @Schema(description = "Original term")
    private String sourceWord;

    @Schema(description = "Replacement words")
    private String targetWord;
}
