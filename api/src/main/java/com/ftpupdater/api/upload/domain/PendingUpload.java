package com.ftpupdater.api.upload.domain;

import java.time.Instant;

/**
 * 직접 올리기(S3 허가증 주소)에서 "올리기를 시작했지만 아직 완료하지 않은" 요청.
 *
 * 앱은 이 요청의 받는 자리(저장소의 incoming/{uploadId})에 파일을 올립니다.
 * 완료 요청이 오면 서버가 확인한 뒤 진짜 자리로 옮기고 기록을 남깁니다.
 * 기한(expiresAt)까지 완료하지 않으면 서버가 정리합니다. (진짜 파일은 그동안 바뀌지 않음)
 *
 * @param uploadId    업로드 번호 (UUID)
 * @param username    시작한 사람의 아이디 (토큰에서). 완료도 이 사람만 할 수 있습니다.
 * @param folderPath  올릴 폴더
 * @param fileName    올릴 파일 이름
 * @param fileSize    앱이 알려 준 크기 (바이트)
 * @param requestedAt 시작한 시각 (서버 시각)
 * @param expiresAt   이 시각까지 완료하지 않으면 정리
 */
public record PendingUpload(String uploadId, String username, String folderPath, String fileName,
                            long fileSize, Instant requestedAt, Instant expiresAt) {

    /** 이 사람이 시작한 요청인가 */
    public boolean isStartedBy(String otherUsername) {
        return username.equals(otherUsername);
    }

    /** 기한이 지났나 */
    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
