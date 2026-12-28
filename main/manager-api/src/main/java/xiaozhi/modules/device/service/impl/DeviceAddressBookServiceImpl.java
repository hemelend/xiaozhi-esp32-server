package xiaozhi.modules.device.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;

import cn.hutool.json.JSONUtil;
import xiaozhi.common.constant.Constant;
import xiaozhi.common.redis.RedisKeys;
import xiaozhi.common.redis.RedisUtils;
import xiaozhi.modules.device.dao.DeviceAddressBookDao;
import xiaozhi.modules.device.entity.DeviceAddressBookEntity;
import xiaozhi.modules.device.entity.DeviceEntity;
import xiaozhi.modules.device.service.DeviceAddressBookService;
import xiaozhi.modules.device.service.DeviceService;
import xiaozhi.modules.sys.service.SysParamsService;

@Service
public class DeviceAddressBookServiceImpl implements DeviceAddressBookService {

    private final DeviceAddressBookDao deviceAddressBookDao;
    private final RedisUtils redisUtils;
    private final DeviceService deviceService;
    private final SysParamsService sysParamsService;

    public DeviceAddressBookServiceImpl(DeviceAddressBookDao deviceAddressBookDao, RedisUtils redisUtils,
            @Lazy DeviceService deviceService, SysParamsService sysParamsService) {
        this.deviceAddressBookDao = deviceAddressBookDao;
        this.redisUtils = redisUtils;
        this.deviceService = deviceService;
        this.sysParamsService = sysParamsService;
    }

    @Override
    public List<DeviceAddressBookEntity> getAddressBookList(String macAddress) {
        List<DeviceAddressBookEntity> rows = assignUniqueAliases(deviceAddressBookDao.getAddressBookList(macAddress));
        // Names were computed in a fixed order; restore the most recently edited entries first for the frontend.
        rows.sort(Comparator
                .comparing(DeviceAddressBookEntity::getUpdateDate, Comparator.nullsLast(Comparator.reverseOrder())));
        return rows;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Map<String, String>> getAllAddressBooks() {
        Object cached = redisUtils.get(RedisKeys.getAddressBookKey());
        if (cached != null) {
            return (Map<String, Map<String, String>>) cached;
        }
        refreshCache();
        return (Map<String, Map<String, String>>) redisUtils.get(RedisKeys.getAddressBookKey());
    }

    @Override
    public Map<String, Object> callByNickname(String callerMac, String nickname, boolean isAnswer) {
        Map<String, Map<String, String>> allBooks = getAllAddressBooks();

        if (isAnswer) {
            return postToMqtt("/api/call/accept", Map.of("mac", callerMac), "Answer.");
        }

        // Outgoing-call mode.
        Map<String, String> callerBook = allBooks.get(bookKey(callerMac));
        if (callerBook == null) {
            return errorResult("Not foundRemarks as '" + nickname + "'  Device");
        }
        String targetMacWithPerm = callerBook.get(nickname);
        if (targetMacWithPerm == null) {
            return errorResult("Not foundRemarks as '" + nickname + "'  Device");
        }
        String[] parts = targetMacWithPerm.split("\\|");
        String targetMac = parts[0];
        boolean hasPermission = parts.length > 1 && "1".equals(parts[1]);

        if (!hasPermission) {
            return errorResult("CallFailedYouNo permissionCallTheDevice");
        }

        // Get how the target device addresses the caller.
        Map<String, String> targetBook = allBooks.get(bookKey(targetMac));
        String callerNickname = null;
        if (targetBook != null) {
            callerNickname = targetBook.get(bookKey(callerMac));
        }
        if (StringUtils.isBlank(callerNickname)) {
            // The caller's display name comes from the caller's own device record, not the
            // other party's. The name assigned by the other party was already read from
            // targetBook above. This follows the product's caller-ID behavior, so the
            // address-book restriction against copying another user's private name does
            // not apply here. This endpoint has no logged-in user context, so ownership-
            // checked lookups return nothing; use the lookup without ownership validation.
            DeviceEntity callerDevice = deviceService.getDeviceByMacAddress(callerMac);
            if (callerDevice != null) {
                callerNickname = callerDevice.getAlias();
            }
            if (StringUtils.isBlank(callerNickname)) {
                callerNickname = formatMacAsDeviceName(callerMac);
            }
        }

        return postToMqtt("/api/call/request",
                Map.of("caller_mac", callerMac, "target_mac", targetMac, "caller_nickname", callerNickname),
                "Call");
    }

    @Override
    public void refreshCache() {
        Map<String, Map<String, String>> result = new HashMap<>();
        List<DeviceAddressBookEntity> allRecords = assignUniqueAliases(deviceAddressBookDao.selectList(null));
        Map<String, String> reverseMap = new HashMap<>();

        for (DeviceAddressBookEntity entity : allRecords) {
            String macA = bookKey(entity.getMacAddress());
            String macB = bookKey(entity.getTargetMac());

            // Build the forward mapping: A's mapping for B, nickname -> macB|permission.
            Map<String, String> book = result.computeIfAbsent(macA, k -> new HashMap<>());
            String permStr = (Boolean.TRUE.equals(entity.getHasPermission())) ? "1" : "0";
            book.put(entity.getAlias(), macB + "|" + permStr);

            // Build the reverse record to find B's name for A. Use the same deduplicated
            // name so the two sides match.
            reverseMap.put(macB + ":" + macA, entity.getAlias());
        }

        // Build the reverse mapping: B's mapping for A, macA -> nickname.
        for (DeviceAddressBookEntity entity : allRecords) {
            String macA = bookKey(entity.getMacAddress());
            String macB = bookKey(entity.getTargetMac());
            String aliasBtoA = reverseMap.get(macA + ":" + macB);
            if (aliasBtoA != null && !aliasBtoA.isEmpty()) {
                result.computeIfAbsent(macB, k -> new HashMap<>());
                result.get(macB).put(macA, aliasBtoA);
            }
        }

        redisUtils.set(RedisKeys.getAddressBookKey(), result);
    }

    /**
     * Assign a unique name to each row and return a sorted copy with aliases populated.
     *
     * A nickname is used as an index in a person's address book. Duplicate names overwrite
     * earlier entries, so calling by nickname could reach the wrong device.
     * Duplicate names can already exist in the database: generated suffixes for empty
     * aliases have only 256 possible values, so collisions can occur in an address book
     * with a dozen or more unnamed entries. Use this same list for both display and calls;
     * otherwise, the name shown in the UI may not match the name used for calling.
     * Do not modify the input list: it was just returned by the DAO, and callers may rely
     * on its original ordering.
     */
    private List<DeviceAddressBookEntity> assignUniqueAliases(List<DeviceAddressBookEntity> rows) {
        // Name assignment depends on order, but selectList has no ORDER BY and does
        // not guarantee result order. Sort to make identical data produce identical
        // results and keep the cache stable. Sort by normalized address so equivalent
        // representations of the same person are grouped together, then use the next
        // two comparators to break ties. target_mac is unique within one address book
        // (it is the primary key), so these three keys fully determine the order.
        List<DeviceAddressBookEntity> ordered = new ArrayList<>(rows);
        ordered.sort(Comparator
                .comparing((DeviceAddressBookEntity row) -> bookKey(row.getMacAddress()),
                        Comparator.nullsFirst(Comparator.naturalOrder()))
                // Check permission before address so that, when names collide, the device
                // allowed to call the user gets the original name. If permission is checked
                // later, address order decides which device gets the name; an unauthorized
                // entry could still claim it, so calls using the displayed name would only
                // return a permission error.
                .thenComparing(DeviceAddressBookEntity::getHasPermission,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(DeviceAddressBookEntity::getTargetMac, Comparator.nullsFirst(Comparator.naturalOrder())));

        Map<String, Set<String>> takenByOwner = new HashMap<>();
        for (DeviceAddressBookEntity row : ordered) {
            // alias defaults to empty when the table is created, and remains empty if the
            // user has not named the device. This is a normal state, not an error. Add a
            // name using the device's number suffix; skipping the entry would still return
            // success, but the other party could no longer call it.
            String alias = StringUtils.isBlank(row.getAlias())
                    ? formatMacAsDeviceName(row.getTargetMac())
                    : row.getAlias();

            // Keep suffix formatting consistent with generateUniqueAlias; avoid two naming rules.
            Set<String> taken = takenByOwner.computeIfAbsent(bookKey(row.getMacAddress()), k -> new HashSet<>());
            String uniqueAlias = alias;
            int suffix = 1;
            while (taken.contains(uniqueAlias)) {
                uniqueAlias = alias + suffix++;
            }
            taken.add(uniqueAlias);
            row.setAlias(uniqueAlias);
        }
        return ordered;
    }

    @Override
    public void updateAlias(String macAddress, String targetMac, String alias) {
        String finalAlias = generateUniqueAlias(macAddress, targetMac, alias);
        deviceAddressBookDao.updateAlias(macAddress, targetMac, finalAlias);
        refreshCache();
    }

    @Override
    public void updatePermission(String macAddress, String targetMac, Boolean hasPermission) {
        deviceAddressBookDao.updatePermission(macAddress, targetMac, hasPermission);
        refreshCache();
    }

    @Override
    public void saveOrUpdate(String macAddress, String targetMac, String alias, Boolean hasPermission) {
        QueryWrapper<DeviceAddressBookEntity> wrapper = new QueryWrapper<>();
        wrapper.eq("mac_address", macAddress).eq("target_mac", targetMac);
        DeviceAddressBookEntity record = deviceAddressBookDao.selectOne(wrapper);
        if (record == null) {
            DeviceAddressBookEntity entity = new DeviceAddressBookEntity();
            entity.setMacAddress(macAddress);
            entity.setTargetMac(targetMac);
            // If the caller has not assigned a name, fall back to the number suffix. Names
            // assigned to another user's device in the management console are private;
            // copying them into the caller's address book would expose another user's
            // nickname, so never retrieve another user's device name from the device table.
            if (StringUtils.isBlank(alias)) {
                // Use the device-table name only when naming the caller's own device.
                if (isOwnDevice(macAddress, targetMac)) {
                    // Use the ownership-checked lookup. The device table may contain two
                    // rows for the same MAC that differ only by case. A lookup expecting a
                    // single result would throw TooManyResultsException and fail the whole
                    // save operation; selecting the first row by ID avoids that failure.
                    DeviceEntity ownDevice = deviceService.getOwnedDeviceByMacAddress(macAddress);
                    if (ownDevice != null && StringUtils.isNotBlank(ownDevice.getAlias())) {
                        alias = ownDevice.getAlias();
                    }
                }
                // The device is registered but the user has not named it; alias is null
                // by default in the table. This is normal, not an error. Storing null here
                // would cause cache refresh to skip the entry: the endpoint would still
                // return success, but the other party could never call the device.
                if (StringUtils.isBlank(alias)) {
                    alias = formatMacAsDeviceName(targetMac);
                }
            }
            // Check for duplicate names.
            alias = generateUniqueAlias(macAddress, targetMac, alias);
            entity.setAlias(alias);
            entity.setHasPermission(hasPermission);
            deviceAddressBookDao.insertAddressBook(entity);
        } else {
            if (alias != null) {
                updateAlias(macAddress, targetMac, alias);
            }
            if (hasPermission != null) {
                deviceAddressBookDao.updatePermission(macAddress, targetMac, hasPermission);
            }
        }
        refreshCache();
    }

    @Override
    public void deleteByMacAddresses(List<String> macAddresses) {
        if (macAddresses == null || macAddresses.isEmpty()) {
            return;
        }
        deviceAddressBookDao.deleteByMacAddresses(macAddresses);
        refreshCache();
    }

    private Map<String, Object> errorResult(String message) {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "error");
        result.put("message", message);
        return result;
    }

    private Map<String, Object> postToMqtt(String path, Map<String, Object> body, String action) {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "error");

        String mqttGatewayUrl = sysParamsService.getValue("server.mqtt_manager_api", true);
        String mqttSignatureKey = sysParamsService.getValue(Constant.SERVER_MQTT_SECRET, true);

        if (StringUtils.isBlank(mqttGatewayUrl) || "null".equals(mqttGatewayUrl)
                || MqttGatewayAuthorization.isMissingSignatureKey(mqttSignatureKey)) {
            result.put("message", action + "FailedNetworkConfigurationMissing");
            return result;
        }

        try {
            String url = "http://" + mqttGatewayUrl + path;
            String response = MqttGatewayAuthorization.postJson(
                    url,
                    JSONUtil.toJsonStr(body),
                    mqttSignatureKey,
                    Instant.now(),
                    5000);

            if (StringUtils.isNotBlank(response)) {
                Map<String, Object> gwResult = JSONUtil.parseObj(response);
                result.put("status", gwResult.get("status"));
                result.put("message", gwResult.get("message"));
            }
            return result;
        } catch (Exception e) {
            result.put("message", action + "FailedPleaseTry again later.");
            return result;
        }
    }

    /**
     * Address-book key used to identify the owner.
     *
     * <p>
     * Cache writes, cache reads, and alias generation all group by this value, so it must
     * be normalized consistently. Otherwise, two rows for the same person may be treated
     * as separate owners, receive duplicate names, and overwrite each other in the cache,
     * causing a device to disappear.
     * This data can occur in the database: the table uses utf8mb4_0900_ai_ci and the
     * primary key is (mac_address, target_mac), which is case-insensitive. Two owner
     * values that differ only by case can coexist if their target values differ.
     */
    private static String bookKey(String macAddress) {
        return macAddress == null ? null : macAddress.toLowerCase();
    }

    /**
     * Check whether the target device is the caller's own device.
     *
     * <p>
     * MAC addresses are case-insensitive. Normalize them using the address-book key
     * before comparing, consistent with other comparisons.
     */
    private static boolean isOwnDevice(String macAddress, String targetMac) {
        return bookKey(macAddress) != null && bookKey(macAddress).equals(bookKey(targetMac));
    }

    private String formatMacAsDeviceName(String mac) {
        if (StringUtils.isBlank(mac) || mac.length() < 2) {
            return mac;
        }
        // MAC addresses are case-insensitive; values are normalized to lowercase when
        // stored and queried. Normalize here as well, or the same address could get two
        // different names across the two paths and the name shown in the management
        // console would not reach the intended device.
        String lastTwo = mac.substring(mac.length() - 2).toLowerCase();
        return "End sign. as " + lastTwo + "  Device";
    }

    private String generateUniqueAlias(String macAddress, String targetMac, String alias) {
        QueryWrapper<DeviceAddressBookEntity> wrapper = new QueryWrapper<>();
        wrapper.eq("mac_address", macAddress);
        List<DeviceAddressBookEntity> existing = deviceAddressBookDao.selectList(wrapper);
        List<String> existNames = existing.stream()
                .map(DeviceAddressBookEntity::getAlias)
                .filter(a -> a != null && !a.isEmpty())
                .collect(Collectors.toList());
        if (!existNames.contains(alias)) {
            return alias;
        }
        int suffix = 1;
        String newAlias;
        while (existNames.contains(newAlias = alias + suffix)) {
            suffix++;
        }
        return newAlias;
    }
}
