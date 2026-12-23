package com.ftpupdater.admin.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml 의 app.jwt 설정값. 두 값 모두 api 서버와 같아야 합니다.
 */
@ConfigurationProperties("app.jwt")
record JwtProperties(String secret, String issuer) {
}
