package com.ftpupdater.api.record.application;

import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import com.ftpupdater.api.record.application.port.out.SaveFileRecordPort;
import org.springframework.stereotype.Service;

/**
 * [유스케이스 구현] 기록 남기기. 공개 입력 포트(FileRecorder)를 구현합니다.
 */
@Service
class FileRecorderService implements FileRecorder {

    private final SaveFileRecordPort savePort;

    FileRecorderService(SaveFileRecordPort savePort) {
        this.savePort = savePort;
    }

    @Override
    public FileRecord save(FileRecord record) {
        return savePort.save(record);
    }
}
