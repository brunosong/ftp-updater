package com.ftpupdater.api.event.domain;

import com.ftpupdater.api.file.FolderPaths;
import com.ftpupdater.api.record.FileRecord;

/**
 * 이벤트를 보낼 곳 하나의 "언제 보내나" 조건. (주소와 본문 모양은 보낼 때만 필요해서 여기에 없음)
 *
 * @param id          보낼 곳 번호
 * @param folderPath  이 폴더와 그 아래에서 생긴 일만. 전체는 "/"
 * @param onNew       새로 올렸을 때 보내나
 * @param onOverwrite 덮어썼을 때 보내나
 * @param onMove      옮겼을 때 보내나
 * @param onDelete    지웠을 때 보내나
 */
public record EventTarget(long id, String folderPath, boolean onNew, boolean onOverwrite,
                          boolean onMove, boolean onDelete) {

    /** 이 기록을 이곳에 알려야 하나 */
    public boolean wants(FileRecord record) {
        return wantsAction(record) && isInsideFolder(record);
    }

    private boolean wantsAction(FileRecord record) {
        return switch (record.action()) {
            case NEW -> onNew;
            case OVERWRITE -> onOverwrite;
            case MOVE -> onMove;
            case DELETE -> onDelete;
            case DOWNLOAD -> false; // 파일이 바뀐 것이 아니라서 알리지 않음
        };
    }

    /** 옮겼으면 이전 폴더와 새 폴더 중 하나라도 안이면 됩니다. 빠져나간 것도 받는 쪽은 알아야 하기 때문입니다. */
    private boolean isInsideFolder(FileRecord record) {
        if (FolderPaths.isSameOrInside(record.folderPath(), folderPath)) {
            return true;
        }
        return record.fromFolderPath() != null && FolderPaths.isSameOrInside(record.fromFolderPath(), folderPath);
    }
}
