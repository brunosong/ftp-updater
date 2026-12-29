package com.ftpupdater.api.event.adapter.out.http;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * 이벤트 설정 (application.yml 의 app.event)
 *
 * @param allowedHosts 부를 수 있는 서버 이름들. 여기에 없는 곳은 관리자가 화면에서 적어도 부르지 않습니다.
 * @param secretKey    인증 키를 암호화한 비밀 키 (32바이트를 Base64 로). 비밀 헤더를 쓰지 않으면 비워도 됨
 */
@ConfigurationProperties(prefix = "app.event")
record EventProperties(List<String> allowedHosts, String secretKey) {
}
