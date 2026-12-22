package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.Requester;
import com.ftpupdater.api.upload.application.port.in.UploadFileUseCase;
import com.ftpupdater.api.upload.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.RelayUploadPort;
import com.ftpupdater.api.upload.application.port.out.SaveFileRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.domain.FileAction;
import com.ftpupdater.api.upload.domain.FileRecord;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Instant;
import java.util.Optional;

/**
 * [유스케이스 구현] 파일 올리기.
 *
 * 순서:
 *   1) 목록(DB)에 같은 파일이 있는지 봅니다. → 있으면 "덮어씀", 없으면 "새로 올림"
 *   2) 받은 내용을 저장합니다. 올리기를 FTP 로 하는 설정이면 FTP 서버로, 아니면 저장소(SFTP)로.
 *   3) 목록(DB)에 파일을 넣거나 고칩니다.
 *   4) 기록을 남깁니다.
 *
 * 저장소에 저장하지 못하면 2) 에서 FileStorageException 이 나고, 목록과 기록은 바뀌지 않습니다.
 * "누가"는 토큰에서 꺼낸 값(requester), "언제"는 서버 시각입니다.
 */
@Service
class UploadFileService implements UploadFileUseCase {

    private static final Logger log = LoggerFactory.getLogger(UploadFileService.class);

    private final FileStoragePort fileStorage;
    private final Optional<RelayUploadPort> relayUploadPort; // app.storage.upload-via 가 ftp 일 때만 있음
    private final LoadStoredFilePort loadStoredFilePort;
    private final SaveStoredFilePort saveStoredFilePort;
    private final SaveFileRecordPort saveRecordPort;

    UploadFileService(FileStoragePort fileStorage, Optional<RelayUploadPort> relayUploadPort,
                      LoadStoredFilePort loadStoredFilePort, SaveStoredFilePort saveStoredFilePort,
                      SaveFileRecordPort saveRecordPort) {
        this.fileStorage = fileStorage;
        this.relayUploadPort = relayUploadPort;
        this.loadStoredFilePort = loadStoredFilePort;
        this.saveStoredFilePort = saveStoredFilePort;
        this.saveRecordPort = saveRecordPort;
    }

    @Override
    public FileRecord upload(Requester requester, String folderPath, String fileName, InputStream content) {
        // 1) 새로 올림인지 덮어씀인지
        FileAction action = FileAction.NEW;
        if (loadStoredFilePort.findFile(folderPath, fileName).isPresent()) {
            action = FileAction.OVERWRITE;
        }

        // 2) 저장
        long fileSize = save(folderPath, fileName, content);
        Instant now = Instant.now();

        // 3) 목록 고치기
        saveStoredFilePort.saveFile(new StoredFile(folderPath, fileName, fileSize, now, requester.displayName()));

        // 4) 기록
        FileRecord record = FileRecord.create(requester.username(), requester.displayName(), action,
                folderPath, fileName, fileSize, requester.clientIp(), requester.clientVersion(), now);
        FileRecord saved = saveRecordPort.save(record);

        log.info("올리기 #{} ({}): {} → {}/{} ({}바이트)", saved.id(), action, requester.username(),
                folderPath, fileName, fileSize);
        return saved;
    }

    private long save(String folderPath, String fileName, InputStream content) {
        if (relayUploadPort.isPresent()) {
            return relayUploadPort.get().save(folderPath, fileName, content);
        }
        return fileStorage.save(folderPath, fileName, content);
    }
}
