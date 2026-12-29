package com.ftpupdater.api.record.application;

import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecordListener;
import com.ftpupdater.api.record.FileRecorder;
import com.ftpupdater.api.record.application.port.out.SaveFileRecordPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * [유스케이스 구현] 기록 남기기. 공개 입력 포트(FileRecorder)를 구현합니다.
 *
 * 기록을 저장하고, 같은 트랜잭션에서 이벤트 모듈에 알립니다.
 * 둘을 따로 하면 기록은 남았는데 서버가 꺼져서 알림이 영영 안 나가는 일이 생깁니다.
 */
@Service
class FileRecorderService implements FileRecorder {

    private final SaveFileRecordPort savePort;
    private final FileRecordListener listener;

    FileRecorderService(SaveFileRecordPort savePort, FileRecordListener listener) {
        this.savePort = savePort;
        this.listener = listener;
    }

    @Override
    @Transactional
    public FileRecord save(FileRecord record) {
        FileRecord saved = savePort.save(record);
        listener.afterSaved(List.of(saved));
        return saved;
    }

    @Override
    @Transactional
    public void saveAll(List<FileRecord> records) {
        List<FileRecord> saved = new ArrayList<>();
        for (FileRecord record : records) {
            saved.add(savePort.save(record));
        }
        listener.afterSaved(saved);
    }
}
