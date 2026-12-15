package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.UploadRecord;

import java.util.List;

/**
 * [입력 포트] 업로드 기록 검색. 최근 것부터 돌려줍니다.
 */
public interface SearchUploadRecordsUseCase {

    List<UploadRecord> search(UploadSearchCondition condition);
}
