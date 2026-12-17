package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.upload.application.port.in.SearchFileRecordsUseCase;
import com.ftpupdater.api.upload.application.port.out.LoadFileRecordPort;
import com.ftpupdater.api.upload.domain.FileRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * [유스케이스 구현] 기록 검색.
 */
@Service
class FileRecordService implements SearchFileRecordsUseCase {

    /** 검색 한 번에 돌려주는 최대 개수 (너무 많이 요청해서 서버가 느려지지 않게) */
    private static final int MAX_SEARCH_SIZE = 100;

    private final LoadFileRecordPort loadPort;

    FileRecordService(LoadFileRecordPort loadPort) {
        this.loadPort = loadPort;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileRecord> search(FileRecordSearchCondition condition) {
        int limitedSize = Math.clamp(condition.size(), 1, MAX_SEARCH_SIZE);
        FileRecordSearchCondition limited = new FileRecordSearchCondition(
                condition.username(), condition.folderPath(), condition.fileName(), condition.action(),
                condition.from(), condition.to(), condition.beforeId(), limitedSize);
        return loadPort.search(limited);
    }
}
