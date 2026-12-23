package com.ftpupdater.admin.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * application.yml 의 app.admin-page 설정값.
 *
 * @param allowedOrigins 관리자 페이지를 여는 주소들. 여기 적은 주소의 페이지만 이 서버를 부를 수 있습니다. (CORS)
 */
@ConfigurationProperties("app.admin-page")
record AdminPageProperties(List<String> allowedOrigins) {
}
