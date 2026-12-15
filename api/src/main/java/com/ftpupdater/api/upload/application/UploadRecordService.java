package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.FinishUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.SearchUploadRecordsUseCase;
import com.ftpupdater.api.upload.application.port.in.StartUploadCommand;
import com.ftpupdater.api.upload.application.port.in.StartUploadUseCase;
import com.ftpupdater.api.upload.application.port.in.UploadRecordNotFoundException;
import com.ftpupdater.api.upload.application.port.in.UploadSearchCondition;
import com.ftpupdater.api.upload.application.port.out.LoadUploadRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveUploadRecordPort;
import com.ftpupdater.api.upload.domain.UploadAction;
import com.ftpupdater.api.upload.domain.UploadRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * [유스케이스 구현] 업로드 기록 남기기와 검색.
 *
 * "언제"는 항상 서버 시각(Instant.now())을 씁니다. 사용자 PC 시계는 틀리거나 바뀔 수 있어서 믿지 않습니다.
 */
@Service
@Transactional
class UploadRecordService implements StartUploadUseCase, FinishUploadUseCase, SearchUploadRecordsUseCase {

    private static final Logger log = LoggerFactory.getLogger(UploadRecordService.class);

    /** 검색 한 번에 돌려주는 최대 개수 (너무 많이 요청해서 서버가 느려지지 않게) */
    private static final int MAX_SEARCH_SIZE = 100;

    private final LoadUploadRecordPort loadPort;
    private final SaveUploadRecordPort savePort;

    UploadRecordService(LoadUploadRecordPort loadPort, SaveUploadRecordPort savePort) {
        this.loadPort = loadPort;
        this.savePort = savePort;
    }

    @Override
    public UploadRecord start(StartUploadCommand command) {
        UploadAction action = decideAction(command.folderPath(), command.fileName());

        UploadRecord record = UploadRecord.start(
                command.username(), command.displayName(),
                command.fileName(), command.fileSize(), command.fileHash(), command.folderPath(),
                action, command.clientIp(), command.clientVersion(),
                Instant.now());
        UploadRecord saved = savePort.save(record);

        log.info("업로드 시작 #{}: {} → {}/{} ({}, {}바이트)", saved.getId(), saved.getUsername(),
                saved.getFolderPath(), saved.getFileName(), action, saved.getFileSize());
        return saved;
    }

    /** 같은 폴더에 같은 이름으로 성공한 업로드가 있으면 "덮어씀", 없으면 "새로 올림" */
    private UploadAction decideAction(String folderPath, String fileName) {
        if (loadPort.existsCompletedUpload(folderPath, fileName)) {
            return UploadAction.OVERWRITE;
        }
        return UploadAction.NEW;
    }

    @Override
    public UploadRecord complete(long uploadId, String requesterUsername) {
        UploadRecord record = findRecord(uploadId);
        record.complete(requesterUsername, Instant.now()); // 본인 확인, 상태 확인은 도메인이 합니다
        UploadRecord saved = savePort.save(record);

        log.info("업로드 완료 #{}: {}/{}", uploadId, saved.getFolderPath(), saved.getFileName());
        return saved;
    }

    @Override
    public UploadRecord fail(long uploadId, String requesterUsername, String reason) {
        UploadRecord record = findRecord(uploadId);
        record.fail(requesterUsername, reason, Instant.now());
        UploadRecord saved = savePort.save(record);

        log.warn("업로드 실패 #{}: {}/{} - {}", uploadId, saved.getFolderPath(), saved.getFileName(), reason);
        return saved;
    }

    private UploadRecord findRecord(long uploadId) {
        return loadPort.findById(uploadId).orElseThrow(() -> new UploadRecordNotFoundException(uploadId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UploadRecord> search(UploadSearchCondition condition) {
        int size = condition.size();
        if (size < 1) {
            size = 1;
        }
        if (size > MAX_SEARCH_SIZE) {
            size = MAX_SEARCH_SIZE;
        }

        UploadSearchCondition limited = new UploadSearchCondition(
                condition.username(), condition.folderPath(), condition.fileName(),
                condition.from(), condition.to(), condition.beforeId(), size);
        return loadPort.search(limited);
    }
}
