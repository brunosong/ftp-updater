package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.application.port.in.FileHistoryCondition;
import com.ftpupdater.api.upload.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.upload.domain.FileRecord;

import java.util.List;

/**
 * [출력 포트] 기록 검색 (DB).
 */
public interface LoadFileRecordPort {

    /** 조건에 맞는 기록을 최근 것부터 */
    List<FileRecord> search(FileRecordSearchCondition condition);

    /** 파일 하나의 기록(그 자리에서 옮겨 나간 것도)을 최근 것부터 */
    List<FileRecord> findFileHistory(FileHistoryCondition condition);
}
