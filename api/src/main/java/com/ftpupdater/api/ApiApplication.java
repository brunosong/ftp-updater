package com.ftpupdater.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.modulith.Modulithic;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * FTP Updater API 서버 시작점.
 *
 * 구조 (Spring Modulith): 이 패키지 바로 아래의 패키지 하나하나가 "모듈"입니다.
 *   - user   : 사용자 계정 (계정 저장, 비밀번호 확인)
 *   - auth   : 로그인과 토큰(JWT) 발급, API 보안 설정
 *   - file   : 파일 목록, 옮기기, 삭제, 저장소(SFTP, S3) 접속
 *   - upload : 올리기
 *   - download : 내려받기
 *   - scan   : 저장소 점검 (목록에 없는 파일 가져오기, 주 1회 대사)
 *   - permission : 폴더 권한 확인 (정하는 일은 관리자 서버)
 *   - record : 기록 남기기와 검색 (누가·언제·무엇을·어디에·어떻게)
 *   - common : 여러 모듈이 같이 쓰는 것 (오류 응답 형식, 요청 로그)
 *
 * 모듈끼리는 상대 모듈의 "맨 위 패키지에 있는 공개 타입"만 쓸 수 있습니다.
 * 규칙을 어기면 ModularityTests 테스트가 실패합니다.
 *
 * @EnableScheduling: 정해진 시각에 도는 작업(@Scheduled)을 켭니다. 예) 다음 달 기록 파티션 미리 만들기
 */
@Modulithic(systemName = "FTP Updater API", sharedModules = "common")
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class ApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiApplication.class, args);
	}

}
