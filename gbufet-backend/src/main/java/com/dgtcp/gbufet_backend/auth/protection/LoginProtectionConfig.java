package com.dgtcp.gbufet_backend.auth.protection;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({RateLimitProperties.class, LockoutProperties.class})
public class LoginProtectionConfig {
}
