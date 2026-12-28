package xiaozhi.modules.agent.Enums;

import xiaozhi.common.utils.JsonUtils;
import xiaozhi.common.utils.JsonRpcTwo;

import java.util.Map;


/**
 * Jiji!MCP JSON-RPC Requestjson
 */
public class XiaoZhiMcpJsonRpcJson {
    //Initiation of the mindmcpRequestjson
    private static final String INITIALIZE_JSON;
    //Jiji!mcpInitialization succeeded,Return Notification Requestjson
    private static final String NOTIFICATIONS_INITIALIZED_JSON;
    //Jiji!mcpAccessmcpTool set requestjson
    private static final String TOOLS_LIST_REQUEST;
    // Delay Loading
    static {
        INITIALIZE_JSON = JsonUtils.toJsonString(new JsonRpcTwo("initialize",
                Map.of(
                        "protocolVersion", "2024-11-05",
                        "capabilities", Map.of(
                                "roots", Map.of("listChanged", false),
                                "sampling", Map.of()),
                        "clientInfo", Map.of(
                                "name", "xz-mcp-broker",
                                "version", "0.0.1")),
                1));
        NOTIFICATIONS_INITIALIZED_JSON = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}";
        TOOLS_LIST_REQUEST = JsonUtils.toJsonString(new JsonRpcTwo("tools/list", null, 2));
    }
    public static String getInitializeJson(){
        return INITIALIZE_JSON;
    }
    public static String getNotificationsInitializedJson(){
        return NOTIFICATIONS_INITIALIZED_JSON;
    }
    public static String getToolsListJson(){
        return TOOLS_LIST_REQUEST;
    }

    /**
     * 带分页cursor的tools/list请求；cursor为空时与无参版本一致
     */
    public static String getToolsListJson(String cursor){
        if (cursor == null || cursor.isEmpty()) {
            return TOOLS_LIST_REQUEST;
        }
        return JsonUtils.toJsonString(new JsonRpcTwo("tools/list",
                Map.of("cursor", cursor), 2));
    }

}
