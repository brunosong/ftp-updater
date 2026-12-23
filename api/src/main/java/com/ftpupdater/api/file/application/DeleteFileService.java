package com.ftpupdater.api.file.application;

import com.ftpupdater.api.permission.FolderAction;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.StoredFileNotFoundException;
import com.ftpupdater.api.file.application.port.in.DeleteFileUseCase;
import com.ftpupdater.api.file.application.port.out.FileStoragePort;
import com.ftpupdater.api.file.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.file.application.port.out.PendingDeletePort;
import com.ftpupdater.api.file.domain.PendingDelete;
import com.ftpupdater.api.record.FileRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * [유스케이스 구현] 파일 지우기.
 *
 * 순서:
 *   1) 지울 권한이 있는지, 목록(DB)에 있는 파일인지 확인 (없으면 StoredFileNotFoundException)
 *   2) "누가 이 파일을 지우려 한다"를 먼저 적어 둠 (pending_delete)
 *   3) 저장소에서 지움
 *   4) 한 트랜잭션으로: 목록에서 빼기 + 기록 + 2) 에서 적은 줄 지우기 (DeleteFinisher)
 *
 * 2) 를 먼저 하는 이유: 3) 과 4) 사이에 서버가 꺼지거나 DB 가 끊겨도 누가 지웠는지 남아 있어야 합니다.
 * 3) 이 실패해도 2) 의 줄은 그대로 둡니다. 저장소가 "실패"라고 답해도 사실은 지워졌을 수 있어서입니다.
 * 남은 줄은 PendingDeleteFinishService 가 저장소를 직접 보고 마무리합니다. (docs/삭제 방식.md)
 */
@Service
class DeleteFileService implements DeleteFileUseCase {

    private static final Logger log = LoggerFactory.getLogger(DeleteFileService.class);

    private final FileStoragePort fileStorage;
    private final LoadStoredFilePort loadStoredFilePort;
    private final PendingDeletePort pendingDeletePort;
    private final DeleteFinisher deleteFinisher;
    private final FolderAccess folderAccess;

    DeleteFileService(FileStoragePort fileStorage, LoadStoredFilePort loadStoredFilePort,
                      PendingDeletePort pendingDeletePort, DeleteFinisher deleteFinisher,
                      FolderAccess folderAccess) {
        this.fileStorage = fileStorage;
        this.loadStoredFilePort = loadStoredFilePort;
        this.pendingDeletePort = pendingDeletePort;
        this.deleteFinisher = deleteFinisher;
        this.folderAccess = folderAccess;
    }

    @Override
    public FileRecord delete(Requester requester, String folderPath, String fileName) {
        // 1) 권한이 있는지, 목록에 있는지
        folderAccess.check(requester.username(), folderPath, FolderAction.CHANGE);
        StoredFile file = loadStoredFilePort.findFile(folderPath, fileName)
                .orElseThrow(() -> new StoredFileNotFoundException(folderPath, fileName));

        // 2) 지우겠다고 먼저 적기
        PendingDelete pending = new PendingDelete(UUID.randomUUID().toString(),
                requester.username(), requester.displayName(), folderPath, fileName, file.fileSize(),
                requester.clientIp(), requester.clientVersion(), Instant.now());
        pendingDeletePort.save(pending);

        // 3) 저장소에서 지우기
        fileStorage.delete(folderPath, fileName);

        // 4) 목록, 기록. 동시에 다른 사람이 먼저 지웠으면 "없는 파일"로 답합니다.
        FileRecord saved = deleteFinisher.finish(pending)
                .orElseThrow(() -> new StoredFileNotFoundException(folderPath, fileName));

        log.info("삭제 #{}: {} → {}/{}", saved.id(), requester.username(), folderPath, fileName);
        return saved;
    }
}
