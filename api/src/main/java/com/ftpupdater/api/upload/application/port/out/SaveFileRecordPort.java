package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.domain.FileRecord;

/**
 * [출력 포트] 기록 저장 (DB).
 */
public interface SaveFileRecordPort {

    /** @return 번호(id)가 붙은 기록 */
    FileRecord save(FileRecord record);
}
