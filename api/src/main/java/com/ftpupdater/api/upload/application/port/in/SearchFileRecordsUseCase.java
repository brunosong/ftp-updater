package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.FileRecord;

import java.util.List;

/**
 * [입력 포트] 기록 검색. 최근 것부터 돌려줍니다.
 */
public interface SearchFileRecordsUseCase {

    /** 기간 안에서 검색. 기간이 없거나 한 달보다 길면 InvalidRecordSearchException */
    List<FileRecord> search(FileRecordSearchCondition condition);

    /** 파일 하나의 이력. 기간 없이 전체 */
    List<FileRecord> findFileHistory(FileHistoryCondition condition);
}
