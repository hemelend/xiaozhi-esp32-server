package xiaozhi.modules.sys.service;

import xiaozhi.common.page.PageData;
import xiaozhi.common.service.BaseService;
import xiaozhi.modules.sys.dto.AdminPageUserDTO;
import xiaozhi.modules.sys.dto.PasswordDTO;
import xiaozhi.modules.sys.dto.SysUserDTO;
import xiaozhi.modules.sys.entity.SysUserEntity;
import xiaozhi.modules.sys.vo.AdminPageUserVO;

/**
 * System Users
 */
public interface SysUserService extends BaseService<SysUserEntity> {

    SysUserDTO getByUsername(String username);

    SysUserDTO getByUserId(Long userId);

    void save(SysUserDTO dto);

    /**
     * Delete Assigned User,And associated data equipment and intelligence
     * 
     * @param ids
     */
    void deleteById(Long ids);

    /**
     * Verify whether changes in passwords are allowed
     * 
     * @param userId      Userid
     * @param passwordDTO Parameters for authenticating passwords
     */
    void changePassword(Long userId, PasswordDTO passwordDTO);

    /**
     * Change password directly,No authentication required
     * 
     * @param userId   Userid
     * @param password Password
     */
    void changePasswordDirectly(Long userId, String password);

    /**
     * Reset Password
     * 
     * @param userId Userid
     * @return Randomly generate coded passwords
     */
    String resetPassword(Long userId);

    /**
     * Administrator Page Break User Information
     * 
     * @param dto Page Break Search Parameters
     * @return User List Page Break Data
     */
    PageData<AdminPageUserVO> page(AdminPageUserDTO dto);

    /**
     * Batch Change User Status
     * 
     * @param status  User Status
     * @param userIds UserIDarray
     */
    void changeStatus(Integer status, String[] userIds);

    /**
     * Access allows user registration
     * 
     * @return Allow users to register
     */
    boolean getAllowUserRegister();
}
