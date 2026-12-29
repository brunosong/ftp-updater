package com.ftpupdater.admin.event.adapter.out.crypto;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 이벤트 설정 (application.yml 의 app.event)
 *
 * @param secretKey 인증 키를 암호화하는 비밀 키 (32바이트를 Base64 로). api 서버와 같아야 합니다. 비밀 헤더를 쓰지 않으면 비워도 됨
 */
@ConfigurationProperties(prefix = "app.event")
record EventSecretProperties(String secretKey) {
}
