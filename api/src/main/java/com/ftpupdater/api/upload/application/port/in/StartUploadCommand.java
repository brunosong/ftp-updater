package com.ftpupdater.api.upload.application.port.in;

/**
 * 업로드 시작에 필요한 값.
 * username, displayName, clientIp 는 클라이언트가 보낸 값이 아니라 서버가 정한 값입니다.
 * (username/displayName 은 토큰에서, clientIp 는 접속 정보에서 꺼냅니다)
 */
public record StartUploadCommand(
        String username,
        String displayName,
        String fileName,
        long fileSize,
        String fileHash,
        String folderPath,
        String clientIp,
        String clientVersion) {
}
