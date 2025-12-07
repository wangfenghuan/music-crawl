package com.wfh.music.music.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @author fenghuanwang
 */
@Component
@ConfigurationProperties(prefix = "api.signature")
@Data
public class SignatureConfig {

    private boolean enabled = true;

    private String appKey = "default-app-key";

    private String appSecret = "default-app-secret";

    private String apiKey = "default-api-key";

    private long timestampValidity = 300000;
}
