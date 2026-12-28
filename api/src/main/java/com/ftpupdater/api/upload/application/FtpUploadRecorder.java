package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.file.FileCatalog;
import com.ftpupdater.api.file.StorageFileState;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.record.FileAction;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import com.ftpupdater.api.upload.application.port.out.PendingFtpUploadPort;
import com.ftpupdater.api.upload.domain.PendingFtpUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * 저장소에 들어온 것을 확인한 FTP 올리기를 목록과 기록에 남깁니다.
 * 앱이 완료를 알렸을 때(FtpDirectUploadService)와 서버가 나중에 찾아냈을 때(FtpUploadSettleService)가 함께 씁니다.
 *
 * 요청 지우기 · 목록 · 기록이 한 트랜잭션입니다. 파일은 이미 바뀌었으므로, 도중에 실패하면
 * 요청이 그대로 남아 있어야 나중에 다시 기록할 수 있습니다.
 */
@Component
class FtpUploadRecorder {

    private static final Logger log = LoggerFactory.getLogger(FtpUploadRecorder.class);

    private final PendingFtpUploadPort pendingFtpUploadPort;
    private final FileCatalog fileCatalog;
    private final FileRecorder fileRecorder;

    FtpUploadRecorder(PendingFtpUploadPort pendingFtpUploadPort, FileCatalog fileCatalog, FileRecorder fileRecorder) {
        this.pendingFtpUploadPort = pendingFtpUploadPort;
        this.fileCatalog = fileCatalog;
        this.fileRecorder = fileRecorder;
    }

    /** @return 남긴 기록. 같은 요청을 다른 쪽이 먼저 기록했으면 비어 있음 */
    @Transactional
    public Optional<FileRecord> record(PendingFtpUpload pending, StorageFileState arrived) {
        if (!pendingFtpUploadPort.delete(pending.uploadId())) {
            return Optional.empty();
        }
        pendingFtpUploadPort.changeStateBefore(pending.folderPath(), pending.fileName(), arrived);

        FileAction action = FileAction.NEW;
        if (fileCatalog.findFile(pending.folderPath(), pending.fileName()).isPresent()) {
            action = FileAction.OVERWRITE;
        }

        Instant now = Instant.now();
        fileCatalog.saveFile(new StoredFile(pending.folderPath(), pending.fileName(), pending.fileSize(),
                now, pending.displayName()));
        FileRecord saved = fileRecorder.save(FileRecord.createUpload(pending.username(), pending.displayName(), action,
                UploadMode.TRANSCODING, pending.folderPath(), pending.fileName(), pending.fileSize(),
                pending.clientIp(), pending.clientVersion(), now));

        log.info("FTP 직접 올리기 {} → 기록 #{} ({}): {} → {}/{} ({}바이트)", pending.uploadId(), saved.id(), action,
                pending.username(), pending.folderPath(), pending.fileName(), pending.fileSize());
        return Optional.of(saved);
    }
}
