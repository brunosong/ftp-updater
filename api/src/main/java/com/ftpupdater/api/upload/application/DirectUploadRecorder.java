package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.file.FileCatalog;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import com.ftpupdater.api.upload.application.port.out.PendingUploadPort;
import com.ftpupdater.api.upload.domain.FinishingUpload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 진짜 자리로 옮긴 직접 올리기를 목록과 기록에 남깁니다.
 * 앱이 완료를 알렸을 때(DirectUploadService)와 멈춘 것을 나중에 끝낼 때(DirectUploadFinishService)가 함께 씁니다.
 *
 * "마무리 중" 줄 지우기 + 목록 + 기록이 한 트랜잭션입니다. 파일은 이미 바뀌었으므로, 도중에 실패하면
 * 줄이 그대로 남아 있어야 나중에 다시 기록할 수 있습니다.
 */
@Component
class DirectUploadRecorder {

    private static final Logger log = LoggerFactory.getLogger(DirectUploadRecorder.class);

    private final PendingUploadPort pendingUploadPort;
    private final FileCatalog fileCatalog;
    private final FileRecorder fileRecorder;

    DirectUploadRecorder(PendingUploadPort pendingUploadPort, FileCatalog fileCatalog, FileRecorder fileRecorder) {
        this.pendingUploadPort = pendingUploadPort;
        this.fileCatalog = fileCatalog;
        this.fileRecorder = fileRecorder;
    }

    /**
     * @param updateList 목록도 고칠지. 이 올리기 뒤에 다른 사람이 같은 파일을 또 바꿨으면 false (기록만 남김)
     * @return 남긴 기록. 다른 쪽이 먼저 끝냈으면 비어 있음 (같은 올리기를 두 번 기록하지 않음)
     */
    @Transactional
    public Optional<FileRecord> record(FinishingUpload upload, boolean updateList) {
        if (!pendingUploadPort.delete(upload.uploadId())) {
            return Optional.empty();
        }
        if (updateList) {
            fileCatalog.saveFile(new StoredFile(upload.folderPath(), upload.fileName(), upload.fileSize(),
                    upload.finishingAt(), upload.displayName()));
        }
        FileRecord saved = fileRecorder.save(FileRecord.createUpload(upload.username(), upload.displayName(),
                upload.action(), UploadMode.NORMAL, upload.folderPath(), upload.fileName(), upload.fileSize(),
                upload.clientIp(), upload.clientVersion(), upload.finishingAt()));
        log.info("직접 올리기 완료 {} → 기록 #{} ({}): {} → {}/{} ({}바이트)", upload.uploadId(), saved.id(),
                upload.action(), upload.username(), upload.folderPath(), upload.fileName(), upload.fileSize());
        return Optional.of(saved);
    }
}
