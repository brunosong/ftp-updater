package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.application.port.in.FileRecordSearchCondition;
import com.ftpupdater.api.upload.application.port.out.LoadFileRecordPort;
import com.ftpupdater.api.upload.application.port.out.SaveFileRecordPort;
import com.ftpupdater.api.upload.domain.FileRecord;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * [출력 어댑터] 기록 포트(SaveFileRecordPort, LoadFileRecordPort)를 JPA로 구현합니다.
 * 도메인 FileRecord ↔ DB용 FileRecordJpaEntity 를 서로 바꿔주는 일도 여기서 합니다.
 */
@Component
class FileRecordPersistenceAdapter implements SaveFileRecordPort, LoadFileRecordPort {

    private final FileRecordJpaRepository repository;

    FileRecordPersistenceAdapter(FileRecordJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public FileRecord save(FileRecord record) {
        FileRecordJpaEntity entity = new FileRecordJpaEntity(
                record.username(), record.displayName(), record.action(),
                record.folderPath(), record.fileName(), record.fileSize(),
                record.clientIp(), record.clientVersion(), record.recordedAt(),
                record.fromFolderPath(), record.moveId());
        return toDomain(repository.save(entity));
    }

    @Override
    public List<FileRecord> search(FileRecordSearchCondition condition) {
        // 폴더 조건: "/images" 를 고르면 "/images" 자신과 "/images/..." 하위 폴더까지
        String folderChildren = null;
        if (condition.folderPath() != null) {
            folderChildren = escapeLike(condition.folderPath()) + "/%";
        }

        // 파일 이름 조건: 대소문자 구분 없이 "이 글자가 들어간 것"
        String fileNameLike = null;
        if (condition.fileName() != null) {
            fileNameLike = "%" + escapeLike(condition.fileName().toLowerCase()) + "%";
        }

        List<FileRecordJpaEntity> entities = repository.search(
                condition.username(), condition.folderPath(), folderChildren, fileNameLike, condition.action(),
                condition.from(), condition.to(), condition.beforeId(),
                Limit.of(condition.size()));

        List<FileRecord> records = new ArrayList<>();
        for (FileRecordJpaEntity entity : entities) {
            records.add(toDomain(entity));
        }
        return records;
    }

    /** LIKE 검색에서 특별한 뜻을 가진 글자(\, %, _)를 보통 글자로 바꿉니다. (예: "a_b" 가 "a?b" 처럼 동작하지 않게) */
    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static FileRecord toDomain(FileRecordJpaEntity e) {
        return new FileRecord(e.getId(), e.getUsername(), e.getDisplayName(), e.getAction(),
                e.getFolderPath(), e.getFileName(), e.getFileSize(),
                e.getClientIp(), e.getClientVersion(), e.getRecordedAt(),
                e.getFromFolderPath(), e.getMoveId());
    }
}
