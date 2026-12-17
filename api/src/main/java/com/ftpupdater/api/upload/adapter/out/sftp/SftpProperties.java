package com.ftpupdater.api.upload.adapter.out.sftp;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * SFTP 접속 설정 (application.yml 의 app.sftp).
 * 비밀번호는 application-local.yaml 이나 환경변수(SFTP_PASSWORD)에만 넣습니다.
 *
 * @param host               SFTP 서버 주소. 비어 있으면 업로드 시 "설정이 없다"는 오류를 냅니다.
 * @param port               포트 (보통 22)
 * @param username           접속 아이디
 * @param password           접속 비밀번호 (비밀값)
 * @param hostKeyFingerprint 접속할 서버가 진짜인지 확인하는 서버 지문. 예: SHA256:abc...
 *                           비어 있으면 접속을 거부하고, 로그에 실제 서버 지문을 알려줍니다.
 * @param basePath           SFTP 서버 안에서 파일을 올릴 맨 위 폴더 (예: /upload). 비우면 서버의 맨 위(/)
 * @param timeout            접속·로그인을 기다리는 최대 시간
 * @param poolSize           동시에 열어 두고 돌려 쓰는 접속 수 (= 동시에 저장소를 쓸 수 있는 작업 수)
 * @param borrowTimeout      접속이 모두 쓰이는 중일 때 차례를 기다리는 최대 시간
 */
@ConfigurationProperties("app.sftp")
public record SftpProperties(
        String host,
        int port,
        String username,
        String password,
        String hostKeyFingerprint,
        String basePath,
        Duration timeout,
        int poolSize,
        Duration borrowTimeout) {
}
