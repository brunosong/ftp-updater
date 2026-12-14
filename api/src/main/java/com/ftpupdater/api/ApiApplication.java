package com.ftpupdater.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.modulith.Modulithic;

/**
 * FTP Updater API 서버 시작점.
 *
 * 구조 (Spring Modulith): 이 패키지 바로 아래의 패키지 하나하나가 "모듈"입니다.
 *   - user   : 사용자 계정 (계정 저장, 비밀번호 확인)
 *   - auth   : 로그인과 토큰(JWT) 발급, API 보안 설정
 *   - common : 여러 모듈이 같이 쓰는 것 (오류 응답 형식, 요청 로그)
 *
 * 모듈끼리는 상대 모듈의 "맨 위 패키지에 있는 공개 타입"만 쓸 수 있습니다.
 * 규칙을 어기면 ModularityTests 테스트가 실패합니다.
 */
@Modulithic(systemName = "FTP Updater API", sharedModules = "common")
@SpringBootApplication
@ConfigurationPropertiesScan
public class ApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiApplication.class, args);
	}

}
