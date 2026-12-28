package xiaozhi.modules.correctword.vo;

import java.util.Date;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "Replacement wordsFilelistVO")
public class CorrectWordFileVO {

    @Schema(description = "Replacement wordsFileID")
    private String id;

    @Schema(description = "OriginalFile name")
    private String fileName;

    @Schema(description = "Replacement wordscount")
    private Integer wordCount;

    @Schema(description = "Replacement wordsContentOne in each lineentry")
    private List<String> content;

    @Schema(description = "Created at")
    private Date createdAt;

    @Schema(description = "Updated at")
    private Date updatedAt;
}
