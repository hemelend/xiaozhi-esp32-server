package xiaozhi.modules.security.service;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Authentication Code
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
public interface CaptchaService {

    /**
     * Picture Authentication Code
     */
    void create(HttpServletResponse response, String uuid) throws IOException;

    /**
     * Authentication Code Effectiveness
     * 
     * @param uuid   uuid
     * @param code   Authentication Code
     * @param delete Whether to delete the authentication code
     * @return true:Success false:Failed
     */
    boolean validate(String uuid, String code, Boolean delete);

    /**
     * Send SMS Authentication Code
     * 
     * @param phone Cell phone.
     */
    void sendSMSValidateCode(String phone);

    /**
     * SMS Authentication Code
     * 
     * @param phone  Cell phone.
     * @param code   Authentication Code
     * @param delete Whether to delete the authentication code
     * @return true:Success false:Failed
     */
    boolean validateSMSValidateCode(String phone, String code, Boolean delete);
}
