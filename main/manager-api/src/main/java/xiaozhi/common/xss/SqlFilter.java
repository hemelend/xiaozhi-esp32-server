package xiaozhi.common.xss;

import org.apache.commons.lang3.StringUtils;

import xiaozhi.common.exception.ErrorCode;
import xiaozhi.common.exception.RenException;

/**
 * SQLFilter
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
public class SqlFilter {

    /**
     * SQLInjecting Filter
     *
     * @param str String to Verify
     */
    public static String sqlInject(String str) {
        if (StringUtils.isBlank(str)) {
            return null;
        }
        // Get rid of it.'|"|;|\Character
        str = str.replace("'", "");
        str = str.replace("\"", "");
        str = str.replace(";", "");
        str = str.replace("\\", "");

        // Convert to lowercase
        str = str.toLowerCase();

        // Invalid Character
        String[] keywords = { "master", "truncate", "insert", "select", "delete", "update", "declare", "alter",
                "drop" };

        // Determines whether or not to contain an invalid character
        for (String keyword : keywords) {
            if (str.contains(keyword)) {
                throw new RenException(ErrorCode.INVALID_SYMBOL);
            }
        }

        return str;
    }
}
