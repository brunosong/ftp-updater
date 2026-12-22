package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.out.PendingDeletePort;
import com.ftpupdater.api.upload.application.port.out.SaveFileRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.domain.FileRecord;
import com.ftpupdater.api.upload.domain.PendingDelete;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

/**
 * 저장소에서 파일이 지워진 뒤의 DB 일을 한 트랜잭션으로 끝냅니다.
 *
 *   "지우는 중" 줄 지우기 + 목록에서 빼기 + 기록 남기기
 *
 * 셋이 모두 되거나 모두 안 됩니다. 그래서 "목록에서는 빠졌는데 기록은 없는" 상태가 생기지 않습니다.
 * 바로 지울 때(DeleteFileService)와 나중에 마무리할 때(PendingDeleteFinishService)가 같이 씁니다.
 */
@Component
class DeleteFinisher {

    private final PendingDeletePort pendingDeletePort;
    private final SaveStoredFilePort saveStoredFilePort;
    private final SaveFileRecordPort saveRecordPort;
    private final TransactionTemplate transaction;

    DeleteFinisher(PendingDeletePort pendingDeletePort, SaveStoredFilePort saveStoredFilePort,
                   SaveFileRecordPort saveRecordPort, TransactionTemplate transaction) {
        this.pendingDeletePort = pendingDeletePort;
        this.saveStoredFilePort = saveStoredFilePort;
        this.saveRecordPort = saveRecordPort;
        this.transaction = transaction;
    }

    /** @return 남긴 기록. 다른 요청이 이미 지우고 기록했으면 비어 있음 (같은 삭제를 두 번 기록하지 않음) */
    Optional<FileRecord> finish(PendingDelete pending) {
        return transaction.execute(status -> removeAndRecord(pending));
    }

    private Optional<FileRecord> removeAndRecord(PendingDelete pending) {
        if (!pendingDeletePort.remove(pending.deleteId())) {
            return Optional.empty(); // 다른 서버가 먼저 마무리함
        }
        if (!saveStoredFilePort.deleteFile(pending.folderPath(), pending.fileName())) {
            return Optional.empty(); // 다른 사람이 같은 파일을 먼저 지우고 기록함
        }
        return Optional.of(saveRecordPort.save(pending.toRecord()));
    }
}
