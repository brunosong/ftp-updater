package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.FileRecord;

import java.util.List;

/**
 * [입력 포트] 기록 검색. 최근 것부터 돌려줍니다.
 */
public interface SearchFileRecordsUseCase {

    List<FileRecord> search(FileRecordSearchCondition condition);
}
