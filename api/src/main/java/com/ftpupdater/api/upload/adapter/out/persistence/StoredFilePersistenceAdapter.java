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
import java.util.Set;

/**
 * [출력 어댑터] 폴더·파일 목록 포트(LoadStoredFilePort, SaveStoredFilePort)를 JPA로 구현합니다.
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
        return toDomainList(fileRepository.findPage(folderPath, afterName, Limit.of(size)));
    }

    @Override
    public List<StoredFile> findAllFiles(String folderPath) {
        return toDomainList(fileRepository.findByFolderPath(folderPath));
    }

    @Override
    public boolean existsFile(String folderPath, String fileName) {
        return fileRepository.existsByFolderPathAndFileName(folderPath, fileName);
    }

    @Override
    public List<String> findAllFolderPaths() {
        return folderRepository.findAllPaths();
    }

    // ═════════════════════════ 쓰기 ═════════════════════════

    @Override
    @Transactional
    public void saveFile(StoredFile file) {
        saveFolder(file.folderPath());

        StoredFileJpaEntity entity = fileRepository
                .findByFolderPathAndFileName(file.folderPath(), file.fileName())
                .orElse(new StoredFileJpaEntity(file.folderPath(), file.fileName()));
        entity.update(file.fileSize(), file.modifiedAt(), file.lastUploadId(), file.uploadedBy());
        fileRepository.save(entity);
    }

    @Override
    @Transactional
    public void deleteFile(String folderPath, String fileName) {
        fileRepository.deleteFile(folderPath, fileName);
    }

    /** 폴더가 없으면 만들고, 상위 폴더로 올라가며 없는 것을 모두 만듭니다. ("/" 는 만들지 않음) */
    @Override
    @Transactional
    public void saveFolder(String folderPath) {
        String path = folderPath;
        while (!FolderPaths.ROOT.equals(path) && !folderRepository.existsByPath(path)) {
            folderRepository.save(new StoredFolderJpaEntity(path, FolderPaths.parentOf(path)));
            path = FolderPaths.parentOf(path);
        }
    }

    @Override
    @Transactional
    public int deleteFolder(String folderPath) {
        int removedFiles = fileRepository.deleteAllInFolder(folderPath);
        folderRepository.deleteByPath(folderPath);
        return removedFiles;
    }

    // ═════════════════════════ 변환 ═════════════════════════

    private static List<StoredFile> toDomainList(List<StoredFileJpaEntity> entities) {
        List<StoredFile> files = new ArrayList<>();
        for (StoredFileJpaEntity e : entities) {
            files.add(new StoredFile(e.getFolderPath(), e.getFileName(), e.getFileSize(),
                    e.getModifiedAt(), e.getLastUploadId(), e.getUploadedBy()));
        }
        return files;
    }
}
