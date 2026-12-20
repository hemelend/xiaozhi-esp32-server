package xiaozhi.modules.device.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Date;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.ibatis.exceptions.TooManyResultsException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import xiaozhi.common.constant.Constant;
import xiaozhi.common.redis.RedisKeys;
import xiaozhi.common.redis.RedisUtils;
import xiaozhi.modules.device.dao.DeviceAddressBookDao;
import xiaozhi.modules.device.entity.DeviceAddressBookEntity;
import xiaozhi.modules.device.entity.DeviceEntity;
import xiaozhi.modules.device.service.DeviceService;
import xiaozhi.modules.sys.service.SysParamsService;

class DeviceAddressBookServiceImplTest {

    private static final String MAC = "00:11:22:33:44:55";
    private static final String OTHER_MAC = "00:11:22:33:44:66";
    private static final String THIRD_MAC = "00:11:22:33:44:77";
    // Pure numbers. MAC It's exactly what it looks like.,It can't be built."Caseless"Two lines
    private static final String HEX_MAC = "00:11:22:33:44:ab";

    @Test
    void newEntryUsesTheDedicatedAddressBookInsertMapping() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());

        service.saveOrUpdate(MAC, OTHER_MAC, "living-room", true);

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        DeviceAddressBookEntity entity = entityCaptor.getValue();
        assertEquals(MAC, entity.getMacAddress());
        assertEquals(OTHER_MAC, entity.getTargetMac());
        assertEquals("living-room", entity.getAlias());
        assertTrue(entity.getHasPermission());
        verify(addressBookDao, never()).insert(any(DeviceAddressBookEntity.class));
    }

    @Test
    void blankAliasOnUnregisteredTargetFallsBackToMacSuffix() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());
        when(deviceService.getOwnedDeviceByMacAddress(anyString())).thenReturn(null);

        service.saveOrUpdate(MAC, OTHER_MAC, null, true);

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        DeviceAddressBookEntity entity = entityCaptor.getValue();
        assertNotNull(entity.getAlias());
        assertEquals("The tail number is66Equipment", entity.getAlias());
        assertTrue(entity.getHasPermission());
        verify(deviceService, never()).getOwnedDeviceByMacAddress(anyString());
    }

    @Test
    void blankAliasOnAnotherDeviceFallsBackToMacSuffixWithoutAskingTheDeviceTable() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());
        DeviceEntity registered = new DeviceEntity();
        registered.setMacAddress(OTHER_MAC);
        registered.setAlias(null);
        when(deviceService.getDeviceByMacAddress(OTHER_MAC)).thenReturn(registered);
        when(deviceService.getOwnedDeviceByMacAddress(OTHER_MAC)).thenReturn(registered);

        service.saveOrUpdate(MAC, OTHER_MAC, null, true);

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        assertEquals("The tail number is66Equipment", entityCaptor.getValue().getAlias(),
                "The equipment that was registered but not named was empty.,Cache refresh will skip this.,They never get through.");
        verify(deviceService, never()).getDeviceByMacAddress(anyString());
        verify(deviceService, never()).getOwnedDeviceByMacAddress(anyString());
    }

    @Test
    void blankAliasOnRegisteredTargetDoesNotTakeOverTheirNickname() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());
        DeviceEntity theirs = new DeviceEntity();
        theirs.setMacAddress(OTHER_MAC);
        theirs.setAlias("Wang's stereo.");
        when(deviceService.getDeviceByMacAddress(OTHER_MAC)).thenReturn(theirs);
        when(deviceService.getOwnedDeviceByMacAddress(OTHER_MAC)).thenReturn(theirs);

        service.saveOrUpdate(MAC, OTHER_MAC, null, true);

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        assertEquals("The tail number is66Equipment", entityCaptor.getValue().getAlias(),
                "The name given to the device on the board was copied into the caller's communication. CONTENTS");
        verify(deviceService, never()).getDeviceByMacAddress(anyString());
        verify(deviceService, never()).getOwnedDeviceByMacAddress(anyString());
    }

    @Test
    void blankAliasOnOwnDeviceUsesTheNameFromItsOwnDeviceRow() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());
        DeviceEntity mine = new DeviceEntity();
        mine.setMacAddress(MAC);
        mine.setAlias("My study.");
        when(deviceService.getOwnedDeviceByMacAddress(MAC)).thenReturn(mine);

        service.saveOrUpdate(MAC, MAC, null, true);

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        assertEquals("My study.", entityCaptor.getValue().getAlias(),
                "Name your equipment.,It's the name on your own device.");
    }

    @Test
    void ownDeviceWithoutAliasInDeviceTableFallsBackToMacSuffix() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());
        DeviceEntity mine = new DeviceEntity();
        mine.setMacAddress(MAC);
        mine.setAlias(null);
        when(deviceService.getOwnedDeviceByMacAddress(MAC)).thenReturn(mine);

        service.saveOrUpdate(MAC, MAC, null, true);

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        assertEquals("The tail number is55Equipment", entityCaptor.getValue().getAlias(),
                "Their own equipment doesn't have a name on the equipment list.,If you lose a name, the cache will skip this.");
    }

    @Test
    void duplicateDeviceRowsDifferingOnlyInCaseDoNotBreakNaming() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());
        // It's the same device. MAC Two lines short of case,The kind that allows one at a time to go straight out of the ordinary.
        when(deviceService.getDeviceByMacAddress(anyString()))
                .thenThrow(new TooManyResultsException("selectOne Collapse two lines of caseless data"));
        DeviceEntity first = new DeviceEntity();
        first.setMacAddress(MAC);
        first.setAlias("My study.");
        when(deviceService.getOwnedDeviceByMacAddress(MAC)).thenReturn(first);

        assertDoesNotThrow(() -> service.saveOrUpdate(MAC, MAC, null, true),
                "Same MAC When two lines are short,You can't bring down the entire interface.");

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        assertEquals("My study.", entityCaptor.getValue().getAlias(),
                "Press it when you hit it. id Take the first one.");
    }

    @Test
    void ownDeviceIsRecognizedWhateverCaseTheAddressIsWrittenIn() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());
        DeviceEntity mine = new DeviceEntity();
        mine.setMacAddress(HEX_MAC);
        mine.setAlias("My study.");
        when(deviceService.getOwnedDeviceByMacAddress(HEX_MAC)).thenReturn(mine);

        service.saveOrUpdate(HEX_MAC, HEX_MAC.toUpperCase(), null, true);

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        assertEquals("My study.", entityCaptor.getValue().getAlias(),
                "The same address is both case and case.,It's like someone else's equipment.");
    }

    @Test
    void explicitAliasIsKeptAsIs() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());

        service.saveOrUpdate(MAC, OTHER_MAC, "Living room", true);

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        assertEquals("Living room", entityCaptor.getValue().getAlias(),
                "It's the address book.,We can't let the logic change.");
        verify(deviceService, never()).getDeviceByMacAddress(anyString());
        verify(deviceService, never()).getOwnedDeviceByMacAddress(anyString());
    }

    @Test
    void blankAliasOnUnregisteredTargetDoesNotBlowUp() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());
        when(deviceService.getOwnedDeviceByMacAddress(anyString())).thenReturn(null);

        assertDoesNotThrow(() -> service.saveOrUpdate(MAC, OTHER_MAC, null, true),
                "If the target device is not registered, the interface will return to normal.,We can't throw out the anomaly.");

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        assertEquals("The tail number is66Equipment", entityCaptor.getValue().getAlias());
    }

    @Test
    void refreshCacheKeepsEntriesWhoseAliasWasNeverFilledIn() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        when(addressBookDao.selectList(null)).thenReturn(List.of(row(MAC, OTHER_MAC, null)));
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, mock(DeviceService.class), mock(SysParamsService.class));

        service.refreshCache();

        Map<String, String> book = cachedBook(service, redisUtils).get(MAC);
        assertNotNull(book, "Empty aliases were skipped,This device will never be able to page again.");
        assertEquals(OTHER_MAC + "|1", book.get("The tail number is66Equipment"));
    }

    @Test
    void refreshCacheDisambiguatesTwoEntriesSharingAnAlias() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        when(addressBookDao.selectList(null)).thenReturn(List.of(
                row(MAC, OTHER_MAC, "Living room"),
                row(MAC, THIRD_MAC, "Living room")));
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, mock(DeviceService.class), mock(SysParamsService.class));

        service.refreshCache();

        Map<String, String> book = cachedBook(service, redisUtils).get(MAC);
        assertEquals(2, book.size(), "There's only one of the two devices that's known for the crash.:" + book);
        assertEquals(OTHER_MAC + "|1", book.get("Living room"));
        assertEquals(THIRD_MAC + "|1", book.get("Living room1"));
    }

    @Test
    void refreshCacheGivesTheSameResultWhateverOrderRowsComeBackIn() {
        DeviceAddressBookEntity first = row(MAC, OTHER_MAC, "Living room");
        DeviceAddressBookEntity second = row(MAC, THIRD_MAC, "Living room");

        Map<String, String> inOrder = refreshAndRead(List.of(first, second));
        Map<String, String> reversed = refreshAndRead(List.of(second, first));

        assertEquals(inOrder, reversed, "The same data has different results.,The name in the cache changes.");
    }

    /**
     * There are two of them. owner Only sizeless rows:Here we go. utf8mb4_0900_ai_ci,
     * Primary Key (mac_address, target_mac) Case insensitive,target It's different..
     * This is the same guy.,You'll have to put it in a lower-case form.
     */
    @Test
    void ownersDifferingOnlyInCaseShareOneBook() {
        String upper = HEX_MAC.toUpperCase();
        assertNotEquals(HEX_MAC, upper, "It's only effective if it actually creates a case difference.");

        Map<String, Map<String, String>> books = refreshAndReadAll(List.of(
                row(upper, OTHER_MAC, "Living room"),
                row(HEX_MAC, THIRD_MAC, "Living room")));

        Map<String, String> book = books.get(HEX_MAC);
        assertNotNull(book, "The same person is counted as two.:" + books.keySet());
        assertEquals(2, book.size(), "There's only one device left.,The other one disappeared from the cache.:" + book);
        assertEquals(OTHER_MAC + "|1", book.get("Living room"));
        assertEquals(THIRD_MAC + "|1", book.get("Living room1"));
        assertEquals(1, books.size(), "The addresses of both forms were split into two.:" + books.keySet());
    }

    @Test
    void listAndCacheAgreeWhenOwnersDifferOnlyInCase() {
        String upper = HEX_MAC.toUpperCase();
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        when(addressBookDao.getAddressBookList(upper)).thenReturn(new ArrayList<>(List.of(
                row(upper, OTHER_MAC, "Living room"), row(HEX_MAC, THIRD_MAC, "Living room"))));
        when(addressBookDao.selectList(null)).thenReturn(List.of(
                row(upper, OTHER_MAC, "Living room"), row(HEX_MAC, THIRD_MAC, "Living room")));
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, mock(DeviceService.class), mock(SysParamsService.class));

        Map<String, String> shownToConsole = namesByTargetMac(service.getAddressBookList(upper));
        assertEquals(2, shownToConsole.size(),
                "Interfaces grouped by original values,Two devices of the same person were counted as one.,There's only one at the front end.:" + shownToConsole);

        service.refreshCache();
        Map<String, String> callableNames = new HashMap<>();
        cachedBook(service, redisUtils).get(HEX_MAC)
                .forEach((name, macAndPerm) -> callableNames.put(name, macAndPerm.split("\\|")[0]));

        assertEquals(shownToConsole, callableNames,
                "Interfaces grouped by original values,Cache by lowercase grouping,User pager with the name you see in front,It wasn't the same device.");
    }

    @Test
    void nameAssignmentDoesNotDependOnWhichSpellingOfTheOwnerCameBack() {
        String upper = HEX_MAC.toUpperCase();
        Map<String, String> expected = Map.of("Living room", OTHER_MAC + "|1", "Living room1", THIRD_MAC + "|1");

        Map<String, String> lowerFirst = refreshAndRead(HEX_MAC, List.of(
                row(HEX_MAC, OTHER_MAC, "Living room"), row(upper, THIRD_MAC, "Living room")));
        Map<String, String> upperFirst = refreshAndRead(HEX_MAC, List.of(
                row(upper, THIRD_MAC, "Living room"), row(HEX_MAC, OTHER_MAC, "Living room")));

        assertEquals(expected, lowerFirst,
                "The name of the same person depends on what's written in the library first.,You can change your name once.");
        assertEquals(expected, upperFirst, "The order should be different.:" + upperFirst);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Map<String, String>> refreshAndReadAll(List<DeviceAddressBookEntity> rows) {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        when(addressBookDao.selectList(null)).thenReturn(rows);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, mock(DeviceService.class), mock(SysParamsService.class));

        service.refreshCache();

        return cachedBook(service, redisUtils);
    }

    private Map<String, String> refreshAndRead(List<DeviceAddressBookEntity> rows) {
        return refreshAndRead(MAC, rows);
    }

    private Map<String, String> refreshAndRead(String owner, List<DeviceAddressBookEntity> rows) {
        return refreshAndReadAll(rows).get(owner);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Map<String, String>> cachedBook(DeviceAddressBookServiceImpl service, RedisUtils redisUtils) {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(redisUtils).set(eq(RedisKeys.getAddressBookKey()), captor.capture());
        return (Map<String, Map<String, String>>) captor.getValue();
    }

    private DeviceAddressBookEntity row(String macAddress, String targetMac, String alias) {
        return row(macAddress, targetMac, alias, Boolean.TRUE);
    }

    private DeviceAddressBookEntity row(String macAddress, String targetMac, String alias, Boolean hasPermission) {
        DeviceAddressBookEntity entity = new DeviceAddressBookEntity();
        entity.setMacAddress(macAddress);
        entity.setTargetMac(targetMac);
        entity.setAlias(alias);
        entity.setHasPermission(hasPermission);
        return entity;
    }

    @Test
    void listAndCacheHandOutTheSameNameForCollidingEntries() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        // Twice. DAO Call one new line each:Name returns to entity,The second time you read the same one was a count.
        // Use variable list,Call. MyBatis Consistency of actual return,Before you blow it up.,The assertion never came.
        when(addressBookDao.getAddressBookList(MAC)).thenReturn(
                new ArrayList<>(List.of(row(MAC, OTHER_MAC, "Living room"), row(MAC, THIRD_MAC, "Living room"))));
        when(addressBookDao.selectList(null)).thenReturn(List.of(
                row(MAC, OTHER_MAC, "Living room"), row(MAC, THIRD_MAC, "Living room")));
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, mock(DeviceService.class), mock(SysParamsService.class));

        Map<String, String> shownToConsole = namesByTargetMac(service.getAddressBookList(MAC));
        service.refreshCache();
        Map<String, String> callableNames = new HashMap<>();
        cachedBook(service, redisUtils).get(MAC)
                .forEach((name, macAndPerm) -> callableNames.put(name, macAndPerm.split("\\|")[0]));

        assertEquals(callableNames, shownToConsole,
                "The interface and the cache are two names.,User's on the front page.,It wasn't the same device.");
    }

    @Test
    void theCallableEntryKeepsThePlainNameWhenTwoCollide() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        // OTHER_MAC Yes. target_mac Get in front.,The unauthorised one will take over first.
        when(addressBookDao.selectList(null)).thenReturn(List.of(
                row(MAC, OTHER_MAC, "Living room", Boolean.FALSE),
                row(MAC, THIRD_MAC, "Living room", Boolean.TRUE)));
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, mock(DeviceService.class), mock(SysParamsService.class));

        service.refreshCache();

        Map<String, String> book = cachedBook(service, redisUtils).get(MAC);
        assertEquals(THIRD_MAC + "|1", book.get("Living room"),
                "The pager was squeezed into a suffix.,The user takes the name point from the front.,The interface will only say no.");
        assertEquals(OTHER_MAC + "|0", book.get("Living room1"));
    }

    @Test
    void listFillsInBlankAliasesSoTheConsoleShowsWhatCanBeCalled() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        when(addressBookDao.getAddressBookList(MAC)).thenReturn(new ArrayList<>(List.of(row(MAC, OTHER_MAC, null))));
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, mock(DeviceService.class), mock(SysParamsService.class));

        List<DeviceAddressBookEntity> rows = service.getAddressBookList(MAC);

        assertEquals("The tail number is66Equipment", rows.get(0).getAlias(),
                "Front-end return display device if empty aliases return First Name,Users call by that name and say they can't find a note.");
    }

    @Test
    void anUppercaseMacGetsTheSameNameWhicheverPathAddsItToTheBook() {
        // That's the only algorithm you call yourself.:Once when you put it in.,The interfaces and caches that follow
        // It's all the same string..If you don't lower-case, the same address calculates two names on two paths.,
        // Users paged as they saw it.,It wasn't the one you just saved.
        //
        // This side of the running period:saveOrUpdate Here's the thing. DTO The address you came to.,It's not one.
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        when(addressBookDao.selectOne(any())).thenReturn(null);
        when(addressBookDao.selectList(null)).thenReturn(List.of());
        when(deviceService.getOwnedDeviceByMacAddress(anyString())).thenReturn(null);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, mock(SysParamsService.class));

        service.saveOrUpdate(MAC, "ff:ee:dd:cc:bb:AB", null, true);

        ArgumentCaptor<DeviceAddressBookEntity> entityCaptor = ArgumentCaptor.forClass(DeviceAddressBookEntity.class);
        verify(addressBookDao).insertAddressBook(entityCaptor.capture());
        assertEquals("The tail number isabEquipment", entityCaptor.getValue().getAlias(),
                "MAC Caseless,At the end of the line, you two need to keep it down.,Otherwise, the interface doesn't match what the call says.");
    }

    /**
     * The interface presses the recently modified front row.
     *
     * <p>
     * The one from the smart console. Vue Yes. targetMac Put alias Join allDevices Yes.,The interface sequence was lost.,
     * This one's right. console No effect.For example, we'll nail this contract.:When is the last time the code is deleted?,
     * It'll be a good example.,Instead of quietly changing the back order of the interface.
     */
    @Test
    void listPutsTheMostRecentlyTouchedEntryFirst() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceAddressBookEntity older = row(MAC, OTHER_MAC, "Living room");
        older.setUpdateDate(new Date(1767321840000L));
        DeviceAddressBookEntity newer = row(MAC, THIRD_MAC, "The study.");
        newer.setUpdateDate(new Date(1778000000000L));
        DeviceAddressBookEntity neverTouched = row(MAC, "00:11:22:33:44:88", "The balcony.");
        when(addressBookDao.getAddressBookList(MAC)).thenReturn(
                new ArrayList<>(List.of(older, neverTouched, newer)));
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, mock(DeviceService.class), mock(SysParamsService.class));

        List<DeviceAddressBookEntity> rows = service.getAddressBookList(MAC);

        assertEquals(List.of("The study.", "Living room", "The balcony."), rows.stream().map(DeviceAddressBookEntity::getAlias).toList(),
                "I think we've changed it recently.,I've never changed the last row.");
    }


    private Map<String, String> namesByTargetMac(List<DeviceAddressBookEntity> rows) {
        Map<String, String> byAlias = new HashMap<>();
        for (DeviceAddressBookEntity row : rows) {
            byAlias.put(row.getAlias(), row.getTargetMac());
        }
        return byAlias;
    }

    @Test
    void callByNicknameFallsBackToMacSuffixWhenCallerHasNoAlias() {
        DeviceAddressBookDao addressBookDao = mock(DeviceAddressBookDao.class);
        RedisUtils redisUtils = mock(RedisUtils.class);
        DeviceService deviceService = mock(DeviceService.class);
        SysParamsService sysParamsService = mock(SysParamsService.class);
        DeviceAddressBookServiceImpl service = new DeviceAddressBookServiceImpl(
                addressBookDao, redisUtils, deviceService, sysParamsService);

        Map<String, Map<String, String>> books = new HashMap<>();
        Map<String, String> callerBook = new HashMap<>();
        callerBook.put("office", OTHER_MAC + "|1");
        books.put(MAC, callerBook);
        when(redisUtils.get(RedisKeys.getAddressBookKey())).thenReturn(books);
        when(deviceService.getDeviceByMacAddress(MAC)).thenReturn(null);
        when(sysParamsService.getValue("server.mqtt_manager_api", true)).thenReturn("127.0.0.1:1883");
        when(sysParamsService.getValue(Constant.SERVER_MQTT_SECRET, true)).thenReturn("gateway-key");

        // The gateway is real. http Call,Put it down.,Or the test will go. 127.0.0.1:1883 That's a real request.
        AtomicReference<String> sentUrl = new AtomicReference<>();
        AtomicReference<String> sentBody = new AtomicReference<>();
        Map<String, Object> result;
        try (MockedStatic<MqttGatewayAuthorization> gateway = mockStatic(MqttGatewayAuthorization.class)) {
            gateway.when(() -> MqttGatewayAuthorization.postJson(
                            anyString(), anyString(), anyString(), any(), anyInt()))
                    .thenAnswer(invocation -> {
                        sentUrl.set(invocation.getArgument(0));
                        sentBody.set(invocation.getArgument(1));
                        return "{\"status\":\"success\",\"message\":\"ok\"}";
                    });
            result = service.callByNickname(MAC, "office", false);
        }

        assertEquals("success", result.get("status"));
        assertEquals("http://127.0.0.1:1883/api/call/request", sentUrl.get());
        assertTrue(sentBody.get().contains("The tail number is55Equipment"),
                "The main caller should return the last name when he's not registered or named.:" + sentBody.get());
    }
}
