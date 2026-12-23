package com.ftpupdater.api.file.application.port.in;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.record.FileRecord;


/**
 * [입력 포트] 파일 지우기. 저장소와 파일 목록(DB)에서 지우고, 기록을 남깁니다.
 */
public interface DeleteFileUseCase {

    /**
     * @return 남긴 기록 (action 이 DELETE)
     * @throws StoredFileNotFoundException 목록에 없을 때
     */
    FileRecord delete(Requester requester, String folderPath, String fileName);
}
