package xiaozhi.modules.correctword.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

@Data
@Schema(description = "CreateReplacement wordsFileDTO")
public class CorrectWordFileCreateDTO {

    @NotBlank(message = "File nameCannot be empty")
    @Schema(description = "File name")
    private String fileName;

    @NotEmpty(message = "Replacement wordsContentCannot be empty")
    @Schema(description = "Replacement content, one entry per line in original-term|replacement format")
    private List<String> content;

    @Schema(description = "File size in bytes; cannot exceed 1 MB")
    private Long fileSize;
}
