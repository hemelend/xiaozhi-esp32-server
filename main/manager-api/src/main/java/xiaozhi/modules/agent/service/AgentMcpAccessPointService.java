package xiaozhi.modules.agent.service;


import java.util.List;

/**
 * SmartMcpAccess point processingservice
 *
 * @author zjy
 */
public interface AgentMcpAccessPointService {
    /**
     * Getting smart.mcpAccess Point Address
     * @param id Smartid
     * @return mcpAccess Point Address
     */
   String getAgentMcpAccessAddress(String id);

    /**
     * Getting smart.mcpList of tools available for access points
     * @param id Smartid
     * @return Tool List
     */
   List<String> getAgentMcpToolsList(String id);
}
