package com.ftpupdater.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * application.yml 의 app.jwt 설정값을 담는 클래스.
 */
@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, Duration expiration, String issuer) {
}
