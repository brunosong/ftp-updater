package com.ftpupdater.api.upload.application.port.in;

/**
 * 파일 삭제 요청.
 * username, displayName(누가), clientIp(어디서)는 클라이언트가 보낸 값이 아니라 서버가 토큰과 접속 정보에서 꺼낸 값입니다.
 */
public record DeleteFileCommand(
        String username,
        String displayName,
        String folderPath,
        String fileName,
        String clientIp,
        String clientVersion) {
}
