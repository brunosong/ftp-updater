package com.ftpupdater.api.upload.application.port.in;

/**
 * 요청한 사람. 기록의 "누가 · 어디서 · 어떻게(버전)" 입니다.
 * 클라이언트가 보낸 값이 아니라, 서버가 로그인 토큰과 접속 정보에서 직접 꺼낸 값을 넣습니다.
 *
 * @param username      아이디 (토큰에서)
 * @param displayName   이름 (토큰에서)
 * @param clientIp      접속 IP
 * @param clientVersion 클라이언트 프로그램 버전 (모르면 null)
 */
public record Requester(String username, String displayName, String clientIp, String clientVersion) {
}
