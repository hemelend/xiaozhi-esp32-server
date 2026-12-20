package xiaozhi.modules.sms.service;

/**
 * Text Service Method Definition Interface
 *
 * @author zjy
 * @since 2025-05-12
 */
public interface SmsService {

    /**
     * Send Authentication Text
     * @param phone Cell phone number
     * @param VerificationCode Authentication Code
     */
    void sendVerificationCodeSms(String phone, String VerificationCode) ;
}
