package com.ftpupdater.api.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * application.yml 의 app.jwt 설정값.
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration expiration, String issuer) {
}
