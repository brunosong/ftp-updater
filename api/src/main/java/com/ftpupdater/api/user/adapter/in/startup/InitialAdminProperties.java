package com.ftpupdater.api.user.adapter.in.startup;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml 의 app.init-admin 설정값.
 */
@ConfigurationProperties("app.init-admin")
public record InitialAdminProperties(String username, String password, String displayName) {
}
