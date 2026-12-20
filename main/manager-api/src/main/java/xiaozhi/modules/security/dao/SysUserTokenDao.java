package xiaozhi.modules.security.dao;

import java.util.Date;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import xiaozhi.common.dao.BaseDao;
import xiaozhi.modules.security.entity.SysUserTokenEntity;

/**
 * System UsersToken
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
@Mapper
public interface SysUserTokenDao extends BaseDao<SysUserTokenEntity> {

    SysUserTokenEntity getByToken(String token);

    SysUserTokenEntity getByUserId(Long userId);

    void logout(@Param("userId") Long userId, @Param("expireDate") Date expireDate);

    /**
     * Old token Change token Yes. CAS Update:Only old token Unexpired and designated user Other Organiser.
     * Returns affected lines(0 Means condition not met = token Has been refreshed or expired).
     */
    int refreshTokenCAS(@Param("userId") Long userId,
            @Param("oldtoken") String oldToken,
            @Param("newtoken") String newToken,
            @Param("newExpire") Date newExpire,
            @Param("updateDate") Date updateDate);
}
