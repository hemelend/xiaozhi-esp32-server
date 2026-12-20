package xiaozhi.modules.sys.dto;

import lombok.Data;
import xiaozhi.modules.sys.enums.ServerActionEnum;

import java.util.Map;

/**
 * Service ActionsDTO
 */
@Data
public class ServerActionPayloadDTO
{
    /**
    * Type(IQC sent it to the service.server)
    */
    private String type;
    /**
    * Actions
    */
    private ServerActionEnum action;
    /**
    * Contents
    */
    private Map<String, Object> content;

    public static ServerActionPayloadDTO build(ServerActionEnum action, Map<String, Object> content) {
        ServerActionPayloadDTO serverActionPayloadDTO = new ServerActionPayloadDTO();
        serverActionPayloadDTO.setAction(action);
        serverActionPayloadDTO.setContent(content);
        serverActionPayloadDTO.setType("server");
        return serverActionPayloadDTO;
    }
    // Privatization
    private ServerActionPayloadDTO() {}
}
