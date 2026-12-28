package xiaozhi.common.xss;

import java.util.Collections;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Data;

/**
 * XSS Configure Item
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
@Data
@ConfigurationProperties(prefix = "renren.xss")
public class XssProperties {
    /**
     * Whether to open XSS
     */
    private boolean enabled;
    /**
     * ExcludedURLList
     */
    private List<String> excludeUrls = Collections.emptyList();
}
