package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.domain.FolderPaths;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * [출력 어댑터] 파일 목록 포트(LoadStoredFilePort, SaveStoredFilePort)를 JPA로 구현합니다.
 * 도메인 StoredFile ↔ DB용 StoredFileJpaEntity 를 서로 바꿔주는 일도 여기서 합니다.
 */
@Component
class StoredFilePersistenceAdapter implements LoadStoredFilePort, SaveStoredFilePort {

    private final StoredFileJpaRepository fileRepository;
    private final StoredFolderJpaRepository folderRepository;

    StoredFilePersistenceAdapter(StoredFileJpaRepository fileRepository, StoredFolderJpaRepository folderRepository) {
        this.fileRepository = fileRepository;
        this.folderRepository = folderRepository;
    }

    // ═════════════════════════ 읽기 ═════════════════════════

    @Override
    public List<String> findChildFolderPaths(String parentPath) {
        List<String> paths = new ArrayList<>();
        for (StoredFolderJpaEntity folder : folderRepository.findByParentPathOrderByPath(parentPath)) {
            paths.add(folder.getPath());
        }
        return paths;
    }

    @Override
    public Map<String, Long> countFilesByFolder(List<String> folderPaths) {
        Map<String, Long> counts = new HashMap<>();
        for (StoredFileJpaRepository.FolderFileCount row : fileRepository.countByFolder(folderPaths)) {
            counts.put(row.getFolderPath(), row.getFileCount());
        }
        return counts;
    }

    @Override
    public Set<String> findFoldersHavingChildren(List<String> folderPaths) {
        return new HashSet<>(folderRepository.findParentsAmong(folderPaths));
    }

    @Override
    public List<StoredFile> findFiles(String folderPath, String afterName, int size) {
        List<StoredFile> files = new ArrayList<>();
        for (StoredFileJpaEntity entity : fileRepository.findPage(folderPath, afterName, Limit.of(size))) {
            files.add(toDomain(entity));
        }
        return files;
    }

    @Override
    public Optional<StoredFile> findFile(String folderPath, String fileName) {
        return fileRepository.findByFolderPathAndFileName(folderPath, fileName)
                .map(StoredFilePersistenceAdapter::toDomain);
    }

    // ═════════════════════════ 쓰기 ═════════════════════════

    @Override
    @Transactional
    public void saveFile(StoredFile file) {
        saveFolder(file.folderPath());

        StoredFileJpaEntity entity = fileRepository
                .findByFolderPathAndFileName(file.folderPath(), file.fileName())
                .orElse(new StoredFileJpaEntity(file.folderPath(), file.fileName()));
        entity.update(file.fileSize(), file.modifiedAt(), file.uploadedBy());
        fileRepository.save(entity);
    }

    @Override
    @Transactional
    public void deleteFile(String folderPath, String fileName) {
        fileRepository.deleteFile(folderPath, fileName);
    }

    /** 폴더가 목록에 없으면 넣고, 상위 폴더로 올라가며 없는 것을 모두 넣습니다. ("/" 는 넣지 않음) */
    private void saveFolder(String folderPath) {
        String path = folderPath;
        while (!FolderPaths.ROOT.equals(path) && !folderRepository.existsByPath(path)) {
            folderRepository.save(new StoredFolderJpaEntity(path, FolderPaths.parentOf(path)));
            path = FolderPaths.parentOf(path);
        }
    }

    private static StoredFile toDomain(StoredFileJpaEntity entity) {
        return new StoredFile(entity.getFolderPath(), entity.getFileName(), entity.getFileSize(),
                entity.getModifiedAt(), entity.getUploadedBy());
    }
}
