package xiaozhi.common.page;

import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * token information
 *
 * @author Jack
 */
@Data
@Schema(description = "tokenInformation")
public class TokenDTO implements Serializable {

    @Schema(description = "Password")
    private String token;

    @Schema(description = "ExpirationTime")
    private int expire;

    @Schema(description = "Client fingerprint")
    private String clientHash;
}
