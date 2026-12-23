package com.ftpupdater.admin.user.application.port.in;

/**
 * 계정을 바꾸는 관리자. 변경 기록의 "누가 · 어디서"가 됩니다.
 * 아이디와 이름은 토큰에서, 주소는 접속 IP 에서 꺼냅니다. 클라이언트가 본문에 적어 보낸 값은 쓰지 않습니다.
 */
public record Operator(String username, String displayName, String clientIp) {
}
