package xiaozhi.modules.security.service;

import xiaozhi.common.page.TokenDTO;
import xiaozhi.common.service.BaseService;
import xiaozhi.common.utils.Result;
import xiaozhi.modules.security.entity.SysUserTokenEntity;
import xiaozhi.modules.sys.dto.PasswordDTO;
import xiaozhi.modules.sys.dto.SysUserDTO;

/**
 * UserToken
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
public interface SysUserTokenService extends BaseService<SysUserTokenEntity> {

    /**
     * Generatetoken
     *
     * @param userId UserID
     */
    Result<TokenDTO> createToken(Long userId);

    /**
     * OldtokenChangetoken,OldtokenIt will expire immediately.
     *
     * @param oldToken OldtokenString
     */
    Result<TokenDTO> refreshToken(String oldToken);

    SysUserDTO getUserByToken(String token);

    /**
     * Exit
     *
     * @param userId UserID
     */
    void logout(Long userId);

    /**
     * Change Password
     *
     * @param userId
     * @param passwordDTO
     */
    void changePassword(Long userId, PasswordDTO passwordDTO);

}