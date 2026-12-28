package com.ftpupdater.api.upload.adapter.out.ftp;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 업체 FTP 업로드 서버 설정 (application.yml 의 app.ftp). enabled(기본 false)가 true 일 때만 씁니다.
 * 비밀번호는 application-local.yaml 이나 환경변수(FTP_PASSWORD)에만 넣습니다.
 *
 * @param host           FTP 서버 주소
 * @param port           포트 (보통 21)
 * @param username       접속 아이디
 * @param password       접속 비밀번호 (비밀값)
 * @param basePath       FTP 서버 안에서 파일을 올릴 맨 위 폴더. 비우면 맨 위(/).
 *                       S3 의 app.s3.files-prefix 와 같은 곳을 가리켜야 합니다. (다르면 올린 파일을 내려받을 수 없음)
 * @param timeout        접속하거나 서버의 답을 기다리는 최대 시간
 * @param maxConnections 동시에 FTP 로 보내는 파일 수
 * @param waitTimeout    모두 보내는 중일 때 차례를 기다리는 최대 시간
 * @param resultCheckCount    FTP 가 실패로 끝났을 때, 그래도 들어갔는지 S3 에서 확인하는 횟수
 * @param resultCheckInterval 그 확인 사이에 쉬는 시간 (조금 늦게 들어오는 경우를 기다림)
 * @param tempFolder     사용자에게서 받은 파일을 잠깐 두는 이 서버의 폴더
 * @param directFromClient true 면 앱이 FTP 로 직접 올림 (위 접속 정보를 로그인한 앱에 내려줌). false 면 이 서버가 받아서 보냄
 */
@ConfigurationProperties("app.ftp")
public record FtpProperties(
        String host,
        int port,
        String username,
        String password,
        String basePath,
        Duration timeout,
        int maxConnections,
        Duration waitTimeout,
        int resultCheckCount,
        Duration resultCheckInterval,
        String tempFolder,
        boolean directFromClient) {

    /** 프로그램의 폴더(/images) → FTP 서버의 폴더(basePath + /images) */
    String remoteDirectory(String folderPath) {
        if (basePath == null || basePath.isBlank()) {
            return folderPath;
        }
        return basePath + folderPath;
    }
}
