package com.ftpupdater.api.record;

import com.ftpupdater.api.common.request.UploadMode;
import java.time.Instant;

/**
 * 기록 한 건 (클라이언트에 돌려주는 것).
 * 검색 결과뿐 아니라 올리기·삭제가 "방금 남긴 기록"을 돌려줄 때도 같은 모양을 쓰므로 다른 모듈에 공개합니다.
 * action: NEW(새로 올림), OVERWRITE(덮어씀), DOWNLOAD(내려받음), DELETE(지움), MOVE(옮김)
 * 옮기기만: fromFolderPath(원래 폴더), moveId(한 번에 옮긴 파일들의 작업 번호). 다른 작업은 null
 * 올리기만: uploadMode(어느 접속으로 올렸는지. NORMAL, TRANSCODING). 옛 기록은 null
 */
public record FileRecordResponse(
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
        String moveId,
        UploadMode uploadMode) {

    public static FileRecordResponse from(FileRecord r) {
        return new FileRecordResponse(r.id(), r.username(), r.displayName(), r.action(),
                r.folderPath(), r.fileName(), r.fileSize(),
                r.clientIp(), r.clientVersion(), r.recordedAt(),
                r.fromFolderPath(), r.moveId(), r.uploadMode());
    }
}
