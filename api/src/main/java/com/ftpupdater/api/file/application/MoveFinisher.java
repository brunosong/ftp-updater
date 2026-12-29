package com.ftpupdater.api.file.application;

import com.ftpupdater.api.file.FolderPaths;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.file.application.port.out.PendingMovePort;
import com.ftpupdater.api.file.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.file.domain.PendingMove;
import com.ftpupdater.api.record.FileRecord;
import com.ftpupdater.api.record.FileRecorder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 저장소에서 옮겨진 뒤의 DB 일을 한 트랜잭션으로 끝냅니다.
 *
 *   "옮기는 중" 줄 지우기 + 목록의 위치 바꾸기 + 파일마다 기록 남기기
 *
 * 셋이 모두 되거나 모두 안 됩니다. 그래서 "목록에서는 옮겨졌는데 기록은 없는" 상태가 생기지 않습니다.
 * 바로 옮길 때(MoveService)와 나중에 마무리할 때(PendingMoveFinishService)가 같이 씁니다.
 */
@Component
class MoveFinisher {

    private final PendingMovePort pendingMovePort;
    private final LoadStoredFilePort loadStoredFilePort;
    private final SaveStoredFilePort saveStoredFilePort;
    private final FileRecorder fileRecorder;

    MoveFinisher(PendingMovePort pendingMovePort, LoadStoredFilePort loadStoredFilePort,
                 SaveStoredFilePort saveStoredFilePort, FileRecorder fileRecorder) {
        this.pendingMovePort = pendingMovePort;
        this.loadStoredFilePort = loadStoredFilePort;
        this.saveStoredFilePort = saveStoredFilePort;
        this.fileRecorder = fileRecorder;
    }

    // ═════════════════════════ 파일 하나 ═════════════════════════

    /** @return 기록을 남겼으면 true. 같은 옮기기를 다른 쪽이 이미 기록했으면 false */
    @Transactional
    public boolean finishFile(PendingMove pending) {
        if (!pendingMovePort.remove(pending.moveId())) {
            return false;
        }
        Optional<StoredFile> oldFile = loadStoredFilePort.findFile(pending.folderPath(), pending.name());
        boolean newPlaceInList = loadStoredFilePort.findFile(pending.targetFolderPath(), pending.name()).isPresent();
        if (oldFile.isEmpty() && newPlaceInList) {
            return false; // 실패한 줄 알고 다시 옮겨서, 그쪽이 이미 기록함
        }

        if (oldFile.isPresent() && !oldFile.get().modifiedAt().isAfter(pending.requestedAt())) {
            changeFileList(pending, newPlaceInList);
        } // 그 밖: 옮긴 뒤에 옛 자리에 새 파일이 올라왔으면 목록의 줄은 새 파일의 것이라 건드리지 않음

        fileRecorder.save(newRecord(pending, pending.folderPath(), pending.targetFolderPath(), pending.name(), pending.fileSize()));
        return true;
    }

    private void changeFileList(PendingMove pending, boolean newPlaceInList) {
        if (newPlaceInList) {
            // 옮겨 간 자리에 그 뒤로 다른 사람이 새로 올림 → 그 줄은 두고, 없어진 옛 자리만 뺌
            saveStoredFilePort.deleteFile(pending.folderPath(), pending.name());
            return;
        }
        saveStoredFilePort.moveFile(pending.folderPath(), pending.name(), pending.targetFolderPath());
    }

    // ═════════════════════════ 폴더 통째로 ═════════════════════════

    /** @return 옮긴 파일 수. 같은 옮기기를 다른 쪽이 이미 기록했으면 비어 있음 */
    @Transactional
    public Optional<Integer> finishFolder(PendingMove pending) {
        if (!pendingMovePort.remove(pending.moveId())) {
            return Optional.empty();
        }
        List<StoredFile> files = loadStoredFilePort.findAllFilesInside(pending.oldPath()); // 옮기기 전 위치
        saveStoredFilePort.moveFolder(pending.oldPath(), pending.newPath());
        List<FileRecord> records = new ArrayList<>();
        for (StoredFile file : files) {
            String newFolderPath = FolderPaths.replaceStart(file.folderPath(), pending.oldPath(), pending.newPath());
            records.add(newRecord(pending, file.folderPath(), newFolderPath, file.fileName(), file.fileSize()));
        }
        fileRecorder.saveAll(records);
        return Optional.of(files.size());
    }

    private static FileRecord newRecord(PendingMove pending, String fromFolderPath, String folderPath, String fileName,
                                        long fileSize) {
        return FileRecord.createMove(pending.username(), pending.displayName(),
                fromFolderPath, folderPath, fileName, fileSize,
                pending.clientIp(), pending.clientVersion(), pending.requestedAt(), pending.moveId());
    }
}
