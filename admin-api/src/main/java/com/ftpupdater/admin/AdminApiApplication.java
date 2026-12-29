package com.ftpupdater.admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.modulith.Modulithic;

/**
 * FTP Updater 관리자 서버 시작점.
 * 관리자만 쓰는 기능을 모읍니다. 데스크톱 프로그램은 이 서버를 부르지 않습니다. (그쪽은 api 서버)
 *
 * 구조 (Spring Modulith): 이 패키지 바로 아래의 패키지 하나하나가 "모듈"입니다.
 *   - user   : 사용자 계정 관리
 *   - permission : 그룹과 폴더 권한 정하기
 *   - event  : 파일이 바뀌면 알릴 곳 정하기, 못 보낸 이벤트 다시 보내기
 *   - auth   : 토큰(JWT) 확인, 관리자만 들어오게 막기
 *   - common : 여러 모듈이 같이 쓰는 것 (오류 응답 형식, 요청 로그)
 *
 * api 서버와 나눈 일:
 *   - 로그인(토큰 만들기)과 표 만들기·바꾸기(Flyway)는 api 서버만 합니다.
 *   - 이 서버는 같은 DB 를 쓰고, api 가 만든 토큰을 확인만 합니다.
 */
@Modulithic(systemName = "FTP Updater Admin API", sharedModules = "common")
@SpringBootApplication
@ConfigurationPropertiesScan
public class AdminApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(AdminApiApplication.class, args);
	}

}
