package com.dgtcp.gbufet_backend.auth.twofa.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(OtpProperties.class)
public class OtpConfig {

    /** Horloge injectée ({@code OtpStore}, {@code LoginRateLimiter}, {@code AccountLockout}) pour pouvoir tester les délais. */
    @Bean
    public Clock otpClock() {
        return Clock.systemUTC();
    }
}
