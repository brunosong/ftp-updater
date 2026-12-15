package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.domain.UploadAction;
import com.ftpupdater.api.upload.domain.UploadRecord;
import com.ftpupdater.api.upload.domain.UploadStatus;

import java.time.Instant;

/** 업로드 기록 한 건 (클라이언트에 돌려주는 것). */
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
        String failReason) {

    static UploadRecordResponse from(UploadRecord r) {
        return new UploadRecordResponse(r.getId(), r.getUsername(), r.getDisplayName(),
                r.getFileName(), r.getFileSize(), r.getFileHash(), r.getFolderPath(),
                r.getAction(), r.getClientIp(), r.getClientVersion(),
                r.getStartedAt(), r.getFinishedAt(), r.getStatus(), r.getFailReason());
    }
}
