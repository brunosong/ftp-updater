package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.UploadModeNotSupportedException;
import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.file.FileCatalog;
import com.ftpupdater.api.file.StorageContentPort;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import com.ftpupdater.api.upload.application.port.in.UploadFileUseCase;
import com.ftpupdater.api.upload.application.port.out.RelayUploadPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Instant;
import java.util.Optional;

/**
 * [유스케이스 구현] 파일 올리기.
 *
 * 순서: (맨 먼저 이 폴더에 이 접속으로 올릴 권한이 있는지 확인)
 *   1) 목록(DB)에 같은 파일이 있는지 봅니다. → 있으면 "덮어씀", 없으면 "새로 올림"
 *   2) 받은 내용을 저장합니다. 트랜스코딩 접속이면 업체 FTP 서버로, 일반 접속이면 저장소(SFTP)로.
 *   3) 목록(DB)에 파일을 넣거나 고칩니다.
 *   4) 기록을 남깁니다.
 *
 * 저장소에 저장하지 못하면 2) 에서 FileStorageException 이 나고, 목록과 기록은 바뀌지 않습니다.
 * "누가"는 토큰에서 꺼낸 값(requester), "언제"는 서버 시각입니다.
 */
@Service
class UploadFileService implements UploadFileUseCase {

    private static final Logger log = LoggerFactory.getLogger(UploadFileService.class);

    private final StorageContentPort storageContent;
    private final Optional<RelayUploadPort> relayUploadPort; // 업체 FTP 를 설정했을 때만 있음 (app.ftp.enabled)
    private final FileCatalog fileCatalog;
    private final FileRecorder fileRecorder;
    private final FolderAccess folderAccess;

    UploadFileService(StorageContentPort storageContent, Optional<RelayUploadPort> relayUploadPort,
                      FileCatalog fileCatalog, FileRecorder fileRecorder, FolderAccess folderAccess) {
        this.storageContent = storageContent;
        this.relayUploadPort = relayUploadPort;
        this.fileCatalog = fileCatalog;
        this.fileRecorder = fileRecorder;
        this.folderAccess = folderAccess;
    }

    @Override
    public FileRecord upload(Requester requester, UploadMode mode, String folderPath, String fileName, InputStream content) {
        folderAccess.checkUpload(requester.username(), folderPath, mode);

        // 1) 새로 올림인지 덮어씀인지
        FileAction action = FileAction.NEW;
        if (fileCatalog.findFile(folderPath, fileName).isPresent()) {
            action = FileAction.OVERWRITE;
        }

        // 2) 저장
        long fileSize = save(mode, folderPath, fileName, content);
        Instant now = Instant.now();

        // 3) 목록 고치기
        fileCatalog.saveFile(new StoredFile(folderPath, fileName, fileSize, now, requester.displayName()));

        // 4) 기록
        FileRecord record = FileRecord.createUpload(requester.username(), requester.displayName(), action, mode,
                folderPath, fileName, fileSize, requester.clientIp(), requester.clientVersion(), now);
        FileRecord saved = fileRecorder.save(record);

        log.info("올리기 #{} ({}, {}): {} → {}/{} ({}바이트)", saved.id(), action, mode, requester.username(),
                folderPath, fileName, fileSize);
        return saved;
    }

    private long save(UploadMode mode, String folderPath, String fileName, InputStream content) {
        if (mode == UploadMode.TRANSCODING) {
            RelayUploadPort ftp = relayUploadPort.orElseThrow(UploadModeNotSupportedException::new);
            return ftp.save(folderPath, fileName, content);
        }
        return storageContent.save(folderPath, fileName, content);
    }
}
