package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.application.port.out.UploadTarget;
import com.ftpupdater.api.upload.domain.UploadAction;
import com.ftpupdater.api.upload.domain.UploadRecord;
import com.ftpupdater.api.upload.domain.UploadStatus;

import java.time.Instant;
import java.util.Map;

/**
 * 업로드 기록 한 건 (클라이언트에 돌려주는 것).
 * uploadTarget 은 업로드를 시작할 때만 들어 있습니다. (파일을 보낼 곳) 다른 응답에서는 null 입니다.
 */
record UploadRecordResponse(
        Long id,
        String username,
        String displayName,
        String fileName,
        long fileSize,
        String fileHash,
        String folderPath,
        UploadAction action,
        String clientIp,
        String clientVersion,
        Instant startedAt,
        Instant finishedAt,
        UploadStatus status,
        String failReason,
        UploadTargetResponse uploadTarget) {

    /**
     * 파일을 보낼 곳.
     *
     * @param direct  true 면 url(임시 업로드 주소)로 저장소에 직접 PUT 하고, 끝나면 POST /api/uploads/{id}/complete
     *                false 면 url(이 서버 주소)로 PUT 하면 서버가 저장하고 확인까지 끝냄
     * @param url     보낼 주소
     * @param headers 보낼 때 꼭 붙여야 하는 머리글 (direct 일 때)
     */
    record UploadTargetResponse(boolean direct, String url, Map<String, String> headers) {
    }

    static UploadRecordResponse from(UploadRecord r) {
        return create(r, null);
    }

    /** 업로드 시작 응답: 기록 + 파일을 보낼 곳 */
    static UploadRecordResponse started(UploadRecord r, UploadTarget target) {
        if (target.direct()) {
            return create(r, new UploadTargetResponse(true, target.url(), target.headers()));
        }
        String serverUrl = "/api/uploads/" + r.getId() + "/content";
        return create(r, new UploadTargetResponse(false, serverUrl, Map.of()));
    }

    private static UploadRecordResponse create(UploadRecord r, UploadTargetResponse uploadTarget) {
        return new UploadRecordResponse(r.getId(), r.getUsername(), r.getDisplayName(),
                r.getFileName(), r.getFileSize(), r.getFileHash(), r.getFolderPath(),
                r.getAction(), r.getClientIp(), r.getClientVersion(),
                r.getStartedAt(), r.getFinishedAt(), r.getStatus(), r.getFailReason(),
                uploadTarget);
    }
}
