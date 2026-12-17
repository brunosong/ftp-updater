package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.domain.FileAction;
import com.ftpupdater.api.upload.domain.FileRecord;

import java.time.Instant;

/**
 * 기록 한 건 (클라이언트에 돌려주는 것).
 * action: NEW(새로 올림), OVERWRITE(덮어씀), DOWNLOAD(내려받음), DELETE(지움)
 */
record FileRecordResponse(
        Long id,
        String username,
        String displayName,
        FileAction action,
        String folderPath,
        String fileName,
        long fileSize,
        String clientIp,
        String clientVersion,
        Instant recordedAt) {

    static FileRecordResponse from(FileRecord r) {
        return new FileRecordResponse(r.id(), r.username(), r.displayName(), r.action(),
                r.folderPath(), r.fileName(), r.fileSize(),
                r.clientIp(), r.clientVersion(), r.recordedAt());
    }
}
