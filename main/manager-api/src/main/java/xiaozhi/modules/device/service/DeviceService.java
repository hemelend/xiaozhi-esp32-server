package xiaozhi.modules.device.service;

import java.util.Date;
import java.util.List;
import java.util.Map;

import xiaozhi.common.page.PageData;
import xiaozhi.common.service.BaseService;
import xiaozhi.modules.device.dto.DeviceManualAddDTO;
import xiaozhi.modules.device.dto.DevicePageUserDTO;
import xiaozhi.modules.device.dto.DeviceReportReqDTO;
import xiaozhi.modules.device.dto.DeviceReportRespDTO;
import xiaozhi.modules.device.entity.DeviceEntity;
import xiaozhi.modules.device.vo.UserShowDeviceListVO;

public interface DeviceService extends BaseService<DeviceEntity> {
    /**
     * Get device online data.
     */
    String getDeviceOnlineData(String agentId);

    /**
     * Check whether a device is activated.
     */
    DeviceReportRespDTO checkDeviceActive(String macAddress, String clientId,
            DeviceReportReqDTO deviceReport);

    /**
     * Get the device list for the user's specified agent.
     */
    List<DeviceEntity> getUserDevices(Long userId, String agentId);

    /**
     * Get the device list for the user's specified agent with time-zone handling.
     */
    List<UserShowDeviceListVO> getUserDeviceList(Long userId, String agentId);

    /**
     * Unbind a device.
     */
    void unbindDevice(Long userId, String deviceId);

    /**
     * Activate a device.
     */
    Boolean deviceActivation(String agentId, String activationCode);

    /**
     * Delete all devices belonging to this user.
     *
     * @param userId User ID.
     */
    void deleteByUserId(Long userId);

    /**
     * Delete all devices associated with the specified agent.
     *
     * @param agentId Agent ID.
     */
    void deleteByAgentId(String agentId);

    /**
     * Get the number of devices for the specified user.
     *
     * @param userId User ID.
     * @return The number of devices.
     */
    Long selectCountByUserId(Long userId);

    /**
     * Get all device information in pages.
     *
     * @param dto Pagination and search parameters.
     * @return A paginated device list.
     */
    PageData<UserShowDeviceListVO> page(DevicePageUserDTO dto);

    /**
     * Get device information by MAC address.
     *
     * @param macAddress MAC address.
     * @return Device information.
     */
    DeviceEntity getDeviceByMacAddress(String macAddress);

    /**
     * Get device information by MAC address for the currently logged-in user.
     * <p>
     * Returns null if the device does not exist or does not belong to the user;
     * callers do not need to check ownership separately.
     *
     * @param macAddress MAC address.
     * @return The user's device information, or null if it does not exist or access is denied.
     */
    DeviceEntity getOwnedDeviceByMacAddress(String macAddress);

    /**
     * Get the activation code by device ID.
     *
     * @param deviceId Device ID.
     * @return Activation code.
     */
    String geCodeByDeviceId(String deviceId);

    /**
     * Get the most recent connection time for devices associated with this agent.
     *
     * @param agentId Agent ID.
     * @return The most recent device connection time.
     */
    Date getLatestLastConnectionTime(String agentId);

    /**
     * Add a device manually.
     */
    void manualAddDevice(Long userId, DeviceManualAddDTO dto);

    /**
     * Update device connection information.
     */
    void updateDeviceConnectionInfo(String agentId, String deviceId, String appVersion);

    /**
     * Generate a WebSocket authentication token.
     *
     * @param clientId Client ID.
     * @param username Username (usually the deviceId).
     * @return The authentication token string.
     * @throws Exception If token generation fails.
     */
    String generateWebSocketToken(String clientId, String username) throws Exception;

    /**
     * Search for devices by MAC address.
     *
     * @param macAddress MAC address search term.
     * @param userId     User ID.
     * @return The device list.
     */
    List<DeviceEntity> searchDevicesByMacAddress(String macAddress, Long userId);

    /**
     * Get the device tool list.
     */
    Object getDeviceTools(String deviceId);

    /**
     * Call a device tool.
     */
    Object callDeviceTool(String deviceId, String toolName, Map<String, Object> arguments);

    }
