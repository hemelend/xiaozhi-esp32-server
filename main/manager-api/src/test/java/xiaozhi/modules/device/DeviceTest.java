package xiaozhi.modules.device;

import java.util.HashMap;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import lombok.extern.slf4j.Slf4j;
import xiaozhi.common.exception.ErrorCode;
import xiaozhi.common.exception.RenException;
import xiaozhi.common.redis.RedisUtils;
import xiaozhi.modules.sys.dto.SysUserDTO;
import xiaozhi.modules.sys.service.SysUserService;
import xiaozhi.testsupport.IntegrationTestEnvironment;

@Slf4j
@SpringBootTest
@ActiveProfiles("dev")
@DisplayName("Device testing")
public class DeviceTest {

    @BeforeAll
    static void checkDependencies() {
        IntegrationTestEnvironment.requireDatabaseAndRedis();
    }

    @Autowired
    private RedisUtils redisUtils;
    @Autowired
    private SysUserService sysUserService;

    @Test
    public void testRejectWeakPassword() {
        SysUserDTO userDTO = new SysUserDTO();
        userDTO.setUsername("test");
        userDTO.setPassword("weak-password-123");

        RenException exception = Assertions.assertThrows(RenException.class, () -> sysUserService.save(userDTO));
        Assertions.assertEquals(ErrorCode.PASSWORD_WEAK_ERROR, exception.getCode());
    }

    @Test
    @DisplayName("Test write device information")
    public void testWriteDeviceInfo() {
        log.info("Start testing to write device information...");
        // Simulation equipmentMACAddress
        String macAddress = "00:11:22:33:44:66";
        // Simulation Device Validation Code
        String deviceCode = "123456";

        HashMap<String, Object> map = new HashMap<>();
        map.put("mac_address", macAddress);
        map.put("activation_code", deviceCode);
        map.put("board", "Hardware Model");
        map.put("app_version", "0.3.13");

        String safeDeviceId = macAddress.replace(":", "_").toLowerCase();
        String cacheDeviceKey = String.format("ota:activation:data:%s", safeDeviceId);
        redisUtils.set(cacheDeviceKey, map, 300);

        String redisKey = "ota:activation:code:" + deviceCode;
        log.info("Redis Key: {}", redisKey);

        // Write Device InformationRedis
        redisUtils.set(redisKey, macAddress, 300);
        log.info("Device information writtenRedis");

        // Authentication for write success
        String savedMacAddress = (String) redisUtils.get(redisKey);
        log.info("FromRedisReadMACAddress: {}", savedMacAddress);

        // Use assertion authentication
        Assertions.assertNotNull(savedMacAddress, "FromRedisReadMACAddress should not be empty");
        Assertions.assertEquals(macAddress, savedMacAddress, "SavedMACAddress & OriginalMACAddress does not match");

        log.info("Test complete.");
    }
}
