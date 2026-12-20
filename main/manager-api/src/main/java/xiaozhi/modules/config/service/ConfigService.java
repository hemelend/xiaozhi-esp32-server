package xiaozhi.modules.config.service;

import java.util.List;
import java.util.Map;

public interface ConfigService {
    /**
     * Get Server Configuration
     *
     * @param isCache Cache
     * @return Configure Information
     */
    Map<String, Object> getConfig(Boolean isCache);

    /**
     * Get Smart Model Configuration
     *
     * @param macAddress     MACAddress
     * @param selectedModule Empirical client model
     * @return Model Configuration Information
     */
    Map<String, Object> getAgentModels(String macAddress, Map<String, String> selectedModule);

    /**
     * Get Smart Replace Words
     *
     * @param macAddress EquipmentMACAddress
     * @return List of replacement words,Format as ["Template1|Template01", "Template2|Template02"]
     */
    List<String> getCorrectWords(String macAddress);
}
