package xiaozhi.modules.agent.service.impl;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import cn.hutool.crypto.digest.DigestUtil;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import xiaozhi.common.constant.Constant;
import xiaozhi.common.utils.AESUtils;
import xiaozhi.common.utils.JsonUtils;
import xiaozhi.modules.agent.Enums.XiaoZhiMcpJsonRpcJson;
import xiaozhi.modules.agent.service.AgentMcpAccessPointService;
import xiaozhi.modules.sys.service.SysParamsService;
import xiaozhi.modules.sys.utils.WebSocketClientManager;

@AllArgsConstructor
@Service
@Slf4j
public class AgentMcpAccessPointServiceImpl implements AgentMcpAccessPointService {
    private SysParamsService sysParamsService;

    @Override
    public String getAgentMcpAccessAddress(String id) {
        // Get the MCP address.
        String url = sysParamsService.getValue(Constant.SERVER_MCP_ENDPOINT, true);
        if (StringUtils.isBlank(url) || "null".equals(url)) {
            return null;
        }
        URI uri = getURI(url);
        // Get the URL prefix for the agent's MCP endpoint.
        String agentMcpUrl = getAgentMcpUrl(uri);
        // Get the secret.
        String key = getSecretKey(uri);
        // Get the encrypted token.
        String encryptToken = encryptToken(id, key);
        // URL-encode the token.
        String encodedToken = URLEncoder.encode(encryptToken, StandardCharsets.UTF_8);
        // Return the agent MCP path.
        agentMcpUrl = "%s/mcp/?token=%s".formatted(agentMcpUrl, encodedToken);
        return agentMcpUrl;
    }

    @Override
    public List<String> getAgentMcpToolsList(String id) {
        String wsUrl = getAgentMcpAccessAddress(id);
        if (StringUtils.isBlank(wsUrl)) {
            return List.of();
        }

        // Replace /mcp with /call.
        wsUrl = wsUrl.replace("/mcp/", "/call/");

        try {
            // Create the WebSocket connection with a 15-second timeout.
            try (WebSocketClientManager client = WebSocketClientManager.build(
                    new WebSocketClientManager.Builder()
                            .uri(wsUrl)
                            .bufferSize(1024 * 1024)
                            .connectTimeout(8, TimeUnit.SECONDS)
                            .maxSessionDuration(10, TimeUnit.SECONDS))) {

                // Step 1: send the initialization message and wait for a response.
                log.info("SendMCPInitializeMessageAgentID: {}", id);
                client.sendText(XiaoZhiMcpJsonRpcJson.getInitializeJson());

                // Wait for the initialization response (id=1); use response-driven
                // handling instead of a fixed delay.
                List<String> initResponses = client.listenerWithoutClose(response -> {
                    try {
                        Map<String, Object> jsonMap = JsonUtils.parseMap(response);
                        if (jsonMap != null && Integer.valueOf(1).equals(jsonMap.get("id"))) {
                            // Check for a result field, which indicates successful initialization.
                            return jsonMap.containsKey("result") && !jsonMap.containsKey("error");
                        }
                        return false;
                    } catch (Exception e) {
                        log.warn("ParseInitializeResponseFailed: {}", response, e);
                        return false;
                    }
                });

                // Validate the initialization response.
                boolean initSucceeded = false;
                for (String response : initResponses) {
                    try {
                        Map<String, Object> jsonMap = JsonUtils.parseMap(response);
                        if (jsonMap != null && Integer.valueOf(1).equals(jsonMap.get("id"))) {
                            if (jsonMap.containsKey("result")) {
                                log.info("MCPInitializeSuccessAgentID: {}", id);
                                initSucceeded = true;
                                break;
                            } else if (jsonMap.containsKey("error")) {
                                log.error("MCPInitialization failedAgentID: {}, Error: {}", id, jsonMap.get("error"));
                                return List.of();
                            }
                        }
                    } catch (Exception e) {
                        log.warn("Process InitialisationResponseFailed: {}", response, e);
                    }
                }

                if (!initSucceeded) {
                    log.error("NotCopy that.Valid  MCPInitializeResponseAgentID: {}", id);
                    return List.of();
                }

                // Step 2: send the initialization-complete notification only after
                // receiving the initialize response.
                log.info("SendMCPInitializeCompleteAnnouncementsAgentID: {}", id);
                client.sendText(XiaoZhiMcpJsonRpcJson.getNotificationsInitializedJson());
                // Step 3: send the tool-list request immediately without an additional delay.
                log.info("SendMCPToolslistRequestAgentID: {}", id);
                client.sendText(XiaoZhiMcpJsonRpcJson.getToolsListJson());

                // Wait for the tool-list response (id=2).
                List<String> toolsResponses = client.listener(response -> {
                    try {
                        Map<String, Object> jsonMap = JsonUtils.parseMap(response);
                        return jsonMap != null && Integer.valueOf(2).equals(jsonMap.get("id"));
                    } catch (Exception e) {
                        log.warn("ParseToolslistResponseFailed: {}", response, e);
                        return false;
                    }
                });

                // Process the tool-list response.
                for (String response : toolsResponses) {
                    try {
                        Map<String, Object> jsonMap = JsonUtils.parseMap(response);
                        if (jsonMap != null && Integer.valueOf(2).equals(jsonMap.get("id"))) {
                            // Check for a result field.
                            Object resultObj = jsonMap.get("result");
                            if (resultObj instanceof Map<?, ?>) {
                                Map<String, Object> resultMap = JsonUtils.toStringObjectMap(resultObj);
                                Object toolsObj = resultMap.get("tools");
                                if (toolsObj instanceof List<?>) {
                                    List<Map<String, Object>> toolsList = JsonUtils.toStringObjectMapList(toolsObj);
                                    // Extract the tool names.
                                    List<String> result = toolsList.stream()
                                            .map(tool -> String.class.cast(tool.get("name")))
                                            .filter(name -> name != null)
                                            .sorted()
                                            .collect(Collectors.toList());
                                    log.info("SuccessGetMCPToolslistAgentID: {}, Toolscount: {}", id, result.size());
                                    return result;
                                }
                            } else if (jsonMap.containsKey("error")) {
                                log.error("GetToolslistFailedAgentID: {}, Error: {}", id, jsonMap.get("error"));
                                return List.of();
                            }
                        }
                    } catch (Exception e) {
                        log.warn("Process ToollistResponseFailed: {}", response, e);
                    }
                }

                log.warn("Not foundValid  ToolslistResponseAgentID: {}", id);
                return List.of();

            }
        } catch (Exception e) {
            log.error("GetAgent MCP ToolslistFailedAgentID: {},ErrorReason{}", id, e.getMessage());
            return List.of();
        }
    }

    /**
     * Get a URI object.
     *
     * @param url Path.
     * @return URI object.
     */
    private static URI getURI(String url) {
        try {
            return new URI(url);
        } catch (URISyntaxException e) {
            log.error("PathFormat is incorrectPath{}\nErrorInformation:{}", url, e.getMessage());
            throw new RuntimeException("mcp  AddressExistenceErrorPleaseEnterparameters managementUpdatemcpAccess pointsAddress");
        }
    }

    /**
     * Get the secret.
     *
     * @param uri MCP address.
     * @return Secret.
     */
    private static String getSecretKey(URI uri) {
        // Get the parameters.
        String query = uri.getQuery();
        // Get the AES encryption key.
        String str = "keyword=";
        return query.substring(query.indexOf(str) + str.length());
    }

    /**
     * Get the agent MCP endpoint URL.
     *
     * @param uri MCP address.
     * @return Agent MCP endpoint URL.
     */
    private String getAgentMcpUrl(URI uri) {
        // Get the protocol.
        String wsScheme = (uri.getScheme().equals("https")) ? "wss" : "ws";
        // Get the host, port, and path.
        String path = uri.getSchemeSpecificPart();
        // Get the path up to the last slash.
        path = path.substring(0, path.lastIndexOf("/"));
        return wsScheme + ":" + path;
    }

    /**
     * Get the token encrypted from the agent ID.
     *
     * @param agentId Agent ID.
     * @param key     Encryption key.
     * @return Encrypted token.
     */
    private static String encryptToken(String agentId, String key) {
        // Hash the agent ID with MD5.
        String md5 = DigestUtil.md5Hex(agentId);
        // AES requires text as input.
        String json = "{\"agentId\": \"%s\"}".formatted(md5);
        // Use the encrypted value as the token.
        return AESUtils.encrypt(key, json);
    }
}
