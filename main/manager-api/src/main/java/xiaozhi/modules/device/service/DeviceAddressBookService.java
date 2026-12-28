package xiaozhi.modules.device.service;

import java.util.List;
import java.util.Map;

import xiaozhi.modules.device.entity.DeviceAddressBookEntity;

public interface DeviceAddressBookService {

    /**
     * Get Device Address Book List
     */
    List<DeviceAddressBookEntity> getAddressBookList(String macAddress);

    /**
     * Get all devices' address books(Global cache)
     */
    Map<String, Map<String, String>> getAllAddressBooks();

    /**
     * Update aliases
     */
    void updateAlias(String macAddress, String targetMac, String alias);

    /**
     * Update Permissions
     */
    void updatePermission(String macAddress, String targetMac, Boolean hasPermission);

    /**
     * Add or update address book records
     */
    void saveOrUpdate(String macAddress, String targetMac, String alias, Boolean hasPermission);

    /**
     * Refresh Address Record Cache
     */
    void refreshCache();

    /**
     * Call from nickname
     * @param callerMac The main call.MACAddress
     * @param nickname Called Fong nick.
     * @param isAnswer Whether to listen in mode(Skip Permission Check)
     */
    Map<String, Object> callByNickname(String callerMac, String nickname, boolean isAnswer);

    /**
     * Batch deletion of address book records related to equipment
     */
    void deleteByMacAddresses(List<String> macAddresses);
}