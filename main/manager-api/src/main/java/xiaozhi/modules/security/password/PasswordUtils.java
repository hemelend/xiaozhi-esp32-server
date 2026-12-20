package xiaozhi.modules.security.password;

/**
 * Password Toolbar
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
public class PasswordUtils {
    private static PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * Encryption
     *
     * @param str String
     * @return Return Encryption String
     */
    public static String encode(String str) {
        return passwordEncoder.encode(str);
    }

    /**
     * Compare whether the password is equal
     *
     * @param str      Password
     * @param password Encrypted Password
     * @return true:Success false:Failed
     */
    public static boolean matches(String str, String password) {
        return passwordEncoder.matches(str, password);
    }

    public static void main(String[] args) {
        String str = "admin";
        String password = encode(str);

        System.out.println(password);
        System.out.println(matches(str, password));
    }

}
