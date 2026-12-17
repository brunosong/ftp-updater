package com.ftpupdater.api.upload.application.port.out;

import com.ftpupdater.api.upload.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.upload.domain.FileRecord;

import java.util.List;

/**
 * [출력 포트] 기록 검색 (DB).
 */
public interface LoadFileRecordPort {

    /** 조건에 맞는 기록을 최근 것(번호가 큰 것)부터 */
    List<FileRecord> search(FileRecordSearchCondition condition);
}
