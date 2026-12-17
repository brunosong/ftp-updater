package com.ftpupdater.api.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * application.yml 의 app.admin-page 설정값.
 *
 * @param allowedOrigins 관리자 페이지를 여는 주소들. 브라우저는 다른 주소의 페이지가 이 API 를 부르는 것을 막는데,
 *                       여기 적은 주소에서 온 요청만 허락합니다. (CORS) 예: http://localhost:18091
 */
@ConfigurationProperties("app.admin-page")
public record AdminPageProperties(List<String> allowedOrigins) {
}
