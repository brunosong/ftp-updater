package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.DeleteFileCommand;
import com.ftpupdater.api.upload.application.port.in.DeleteFileUseCase;
import com.ftpupdater.api.upload.application.port.in.StoredFileNotFoundException;
import com.ftpupdater.api.upload.application.port.out.FileStorageException;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.SaveUploadRecordPort;
import com.ftpupdater.api.upload.application.port.out.StorageFileInfo;
import com.ftpupdater.api.upload.domain.UploadRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * [유스케이스 구현] 저장소의 파일 지우기.
 *
 * 순서:
 *   1) 저장소에 파일이 있는지 확인 (없으면 목록에서만 빼고 "없는 파일" 오류)
 *   2) 기록을 먼저 남김 (상태: 진행 중)  ← 지우다가 서버가 멈춰도 "누가 지우려 했는지"는 남게
 *   3) 저장소에서 지움 → 실패하면 기록을 "실패"로 끝냄
 *   4) 기록을 "완료"로 끝내고, 파일 목록(DB)에서도 뺌
 *
 * "누가"는 토큰에서, "언제"는 서버 시각입니다.
 * 저장소 작업 동안 DB 트랜잭션을 잡고 있지 않습니다. (NOT_SUPPORTED) 기록은 그때그때 따로 저장됩니다.
 */
@Service
class DeleteFileService implements DeleteFileUseCase {

    private static final Logger log = LoggerFactory.getLogger(DeleteFileService.class);

    private final FileStoragePort fileStorage;
    private final SaveUploadRecordPort saveRecordPort;
    private final SaveStoredFilePort saveStoredFilePort;

    DeleteFileService(FileStoragePort fileStorage, SaveUploadRecordPort saveRecordPort,
                      SaveStoredFilePort saveStoredFilePort) {
        this.fileStorage = fileStorage;
        this.saveRecordPort = saveRecordPort;
        this.saveStoredFilePort = saveStoredFilePort;
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public UploadRecord delete(DeleteFileCommand command) {
        // 1) 저장소에 있는지
        StorageFileInfo file = findInStorage(command.folderPath(), command.fileName());

        // 2) 기록 먼저
        UploadRecord record = UploadRecord.startDelete(
                command.username(), command.displayName(),
                command.fileName(), file.size(), command.folderPath(),
                command.clientIp(), command.clientVersion(), Instant.now());
        record = saveRecordPort.save(record);
        log.info("삭제 시작 #{}: {} → {}/{}", record.getId(), record.getUsername(),
                record.getFolderPath(), record.getFileName());

        // 3) 저장소에서 지우기
        deleteFromStorage(record, command.username());

        // 4) 완료
        record.complete(command.username(), Instant.now());
        UploadRecord saved = saveRecordPort.save(record);
        log.info("삭제 완료 #{}: {}/{}", saved.getId(), saved.getFolderPath(), saved.getFileName());

        removeFromFileList(saved.getFolderPath(), saved.getFileName());
        return saved;
    }

    /** 저장소에 없으면, 목록(DB)에 남아 있던 것도 빼고 "없는 파일" 오류를 냅니다. */
    private StorageFileInfo findInStorage(String folderPath, String fileName) {
        Optional<StorageFileInfo> found = fileStorage.findFile(folderPath, fileName);
        if (found.isEmpty()) {
            log.warn("지우려는 파일이 저장소에 없습니다: {}/{} (목록에서만 뺍니다)", folderPath, fileName);
            removeFromFileList(folderPath, fileName);
            throw new StoredFileNotFoundException(folderPath, fileName);
        }
        return found.get();
    }

    /** 저장소에서 지웁니다. 실패하면 기록을 "실패"로 끝내고 오류를 그대로 던집니다. */
    private void deleteFromStorage(UploadRecord record, String username) {
        try {
            fileStorage.deleteFile(record.getFolderPath(), record.getFileName());
        } catch (FileStorageException e) {
            markFailed(record, username, e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            // 예상하지 못한 오류여도 기록은 반드시 "실패"로 끝냅니다. ("진행 중"으로 남아 있지 않게)
            markFailed(record, username, "서버 오류로 지우지 못했습니다. (" + e.getClass().getSimpleName() + ")");
            throw e;
        }
    }

    private void markFailed(UploadRecord record, String username, String reason) {
        record.fail(username, reason, Instant.now());
        saveRecordPort.save(record);
        log.warn("삭제 실패 #{}: {}/{} - {}", record.getId(), record.getFolderPath(), record.getFileName(), reason);
    }

    /**
     * 파일 목록(DB)에서 뺍니다. 저장소에서는 이미 지워졌으므로 여기서 실패해도 삭제를 실패로 만들지 않습니다.
     * (목록은 다음 동기화 때 맞춰집니다)
     */
    private void removeFromFileList(String folderPath, String fileName) {
        try {
            saveStoredFilePort.deleteFile(folderPath, fileName);
        } catch (RuntimeException e) {
            log.error("파일 목록에서 빼지 못했습니다: {}/{} - 다음 동기화 때 맞춰집니다.", folderPath, fileName, e);
        }
    }
}
