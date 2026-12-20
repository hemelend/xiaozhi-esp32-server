package xiaozhi.modules.sys.service;


import java.util.function.Consumer;

/**
 * Define a system user tool class,Avoiding and user module cycling dependence
 * Like interdependencies between users and equipment,User needs to acquire all equipment,The equipment also requires the user to acquire each device First Name
 * @author zjy
 * @since 2025-4-2
 */
public interface SysUserUtilService {
    /**
     * Grant username
     * @param userId Userid
     * @param setter Grant Method
     */
    void assignUsername( Long userId, Consumer<String> setter);
}
