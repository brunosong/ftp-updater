package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.DeleteFileUseCase;
import com.ftpupdater.api.upload.application.port.in.Requester;
import com.ftpupdater.api.upload.application.port.in.StoredFileNotFoundException;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.SaveFileRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.domain.FileAction;
import com.ftpupdater.api.upload.domain.FileRecord;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * [유스케이스 구현] 파일 지우기.
 *
 * 순서:
 *   1) 목록(DB)에 있는 파일인지 확인 (없으면 StoredFileNotFoundException)
 *   2) 저장소(SFTP)에서 지움
 *   3) 목록(DB)에서 뺌
 *   4) 기록을 남김
 *
 * 저장소에서 지우지 못하면 2) 에서 FileStorageException 이 나고, 목록과 기록은 바뀌지 않습니다.
 */
@Service
class DeleteFileService implements DeleteFileUseCase {

    private static final Logger log = LoggerFactory.getLogger(DeleteFileService.class);

    private final FileStoragePort fileStorage;
    private final LoadStoredFilePort loadStoredFilePort;
    private final SaveStoredFilePort saveStoredFilePort;
    private final SaveFileRecordPort saveRecordPort;

    DeleteFileService(FileStoragePort fileStorage, LoadStoredFilePort loadStoredFilePort,
                      SaveStoredFilePort saveStoredFilePort, SaveFileRecordPort saveRecordPort) {
        this.fileStorage = fileStorage;
        this.loadStoredFilePort = loadStoredFilePort;
        this.saveStoredFilePort = saveStoredFilePort;
        this.saveRecordPort = saveRecordPort;
    }

    @Override
    public FileRecord delete(Requester requester, String folderPath, String fileName) {
        // 1) 목록에 있는지
        StoredFile file = loadStoredFilePort.findFile(folderPath, fileName)
                .orElseThrow(() -> new StoredFileNotFoundException(folderPath, fileName));

        // 2) 저장소에서 지우기
        fileStorage.delete(folderPath, fileName);

        // 3) 목록에서 빼기
        saveStoredFilePort.deleteFile(folderPath, fileName);

        // 4) 기록
        FileRecord record = FileRecord.create(requester.username(), requester.displayName(), FileAction.DELETE,
                folderPath, fileName, file.fileSize(), requester.clientIp(), requester.clientVersion(), Instant.now());
        FileRecord saved = saveRecordPort.save(record);

        log.info("삭제 #{}: {} → {}/{}", saved.id(), requester.username(), folderPath, fileName);
        return saved;
    }
}
