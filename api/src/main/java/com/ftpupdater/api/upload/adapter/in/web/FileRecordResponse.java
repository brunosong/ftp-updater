package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.domain.FileAction;
import com.ftpupdater.api.upload.domain.FileRecord;

import java.time.Instant;

/**
 * 기록 한 건 (클라이언트에 돌려주는 것).
 * action: NEW(새로 올림), OVERWRITE(덮어씀), DOWNLOAD(내려받음), DELETE(지움), MOVE(옮김)
 * 옮기기만: fromFolderPath(원래 폴더), moveId(한 번에 옮긴 파일들의 작업 번호). 다른 작업은 null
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
        Instant recordedAt,
        String fromFolderPath,
        String moveId) {

    static FileRecordResponse from(FileRecord r) {
        return new FileRecordResponse(r.id(), r.username(), r.displayName(), r.action(),
                r.folderPath(), r.fileName(), r.fileSize(),
                r.clientIp(), r.clientVersion(), r.recordedAt(),
                r.fromFolderPath(), r.moveId());
    }
}
