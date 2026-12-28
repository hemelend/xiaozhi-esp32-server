package xiaozhi.modules.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import xiaozhi.modules.sys.enums.ServerActionEnum;

/**
 * SendpythonService-end OperationsDTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EmitSeverActionDTO
{
    @Schema(description = "targetwsAddress")
    @NotEmpty(message = "targetwsAddressCannot be empty")
    private String targetWs;

    @Schema(description = "specifyOperation")
    @NotNull(message = "OperationCannot be empty")
    private ServerActionEnum action;
}
