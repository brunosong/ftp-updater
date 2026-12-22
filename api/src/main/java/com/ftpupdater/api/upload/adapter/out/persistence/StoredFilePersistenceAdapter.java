package com.ftpupdater.api.upload.adapter.out.persistence;

import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.application.port.out.SaveStoredFilePort;
import com.ftpupdater.api.upload.domain.FolderPaths;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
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
        List<StoredFileJpaEntity> entities;
        if (afterName == null) {
            entities = fileRepository.findByFolderPathOrderByFileName(folderPath, Limit.of(size));
        } else {
            entities = fileRepository.findByFolderPathAndFileNameGreaterThanOrderByFileName(folderPath, afterName, Limit.of(size));
        }

        List<StoredFile> files = new ArrayList<>();
        for (StoredFileJpaEntity entity : entities) {
            files.add(toDomain(entity));
        }
        return files;
    }

    @Override
    public Optional<StoredFile> findFile(String folderPath, String fileName) {
        return fileRepository.findByFolderPathAndFileName(folderPath, fileName)
                .map(StoredFilePersistenceAdapter::toDomain);
    }

    @Override
    public boolean folderExists(String folderPath) {
        return folderRepository.existsByPath(folderPath);
    }

    @Override
    public List<StoredFile> findAllFilesInside(String folderPath) {
        List<StoredFile> files = new ArrayList<>();
        for (StoredFileJpaEntity entity : fileRepository.findAllInside(folderPath, childrenPattern(folderPath))) {
            files.add(toDomain(entity));
        }
        return files;
    }

    // ───────── 저장소 점검용 ─────────

    @Override
    public Map<String, StoredFile> findFilesNamed(String folderPath, Collection<String> names) {
        Map<String, StoredFile> filesByName = new HashMap<>();
        if (names.isEmpty()) {
            return filesByName;
        }
        for (StoredFileJpaEntity entity : fileRepository.findByFolderPathAndFileNameIn(folderPath, names)) {
            filesByName.put(entity.getFileName(), toDomain(entity));
        }
        return filesByName;
    }

    @Override
    public Optional<String> findNextFolderPath(String afterPath) {
        return folderRepository.findNextPath(afterPath);
    }

    @Override
    public boolean sortsNamesByByteOrder() {
        String collation = folderRepository.findDatabaseCollation();
        return "C".equals(collation) || "POSIX".equals(collation);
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
    public boolean deleteFile(String folderPath, String fileName) {
        return fileRepository.deleteFile(folderPath, fileName) == 1;
    }

    @Override
    @Transactional
    public void moveFile(String folderPath, String fileName, String targetFolderPath) {
        saveFolder(targetFolderPath);
        fileRepository.findByFolderPathAndFileName(folderPath, fileName)
                .ifPresent(entity -> entity.moveTo(targetFolderPath));
    }

    /**
     * 폴더를 통째로 옮깁니다. 한 트랜잭션이라 중간에 실패하면 하나도 바뀌지 않습니다.
     * 예) "/a/사진" → "/b/사진" 이면 "/a/사진/2026" 폴더는 "/b/사진/2026" 이 되고, 그 안의 파일도 따라갑니다.
     */
    @Override
    @Transactional
    public void moveFolder(String folderPath, String newFolderPath) {
        saveFolder(FolderPaths.parentOf(newFolderPath));
        String children = childrenPattern(folderPath);

        for (StoredFolderJpaEntity folder : folderRepository.findSelfAndInside(folderPath, children)) {
            String newPath = FolderPaths.replaceStart(folder.getPath(), folderPath, newFolderPath);
            folder.moveTo(newPath, FolderPaths.parentOf(newPath));
        }
        for (StoredFileJpaEntity file : fileRepository.findAllInside(folderPath, children)) {
            file.moveTo(FolderPaths.replaceStart(file.getFolderPath(), folderPath, newFolderPath));
        }
    }

    /**
     * 초기 가져오기: 없는 것만 넣습니다. 폴더도 없는 것만 넣습니다.
     * 줄마다 INSERT ... ON CONFLICT DO NOTHING 이라 동시에 누가 올려도 그 사람의 줄을 덮어쓰지 않습니다.
     */
    @Override
    @Transactional
    public int addFilesIfAbsent(List<StoredFile> files) {
        Set<String> checkedFolders = new HashSet<>();
        int addedCount = 0;
        for (StoredFile file : files) {
            if (checkedFolders.add(file.folderPath())) {
                addFolderIfAbsent(file.folderPath());
            }
            addedCount += fileRepository.insertIfAbsent(file.folderPath(), file.fileName(), file.fileSize(),
                    file.modifiedAt());
        }
        return addedCount;
    }

    @Override
    @Transactional
    public void addFoldersIfAbsent(List<String> folderPaths) {
        for (String folderPath : folderPaths) {
            addFolderIfAbsent(folderPath);
        }
    }

    /** 폴더와 그 위 폴더들을 없는 것만 넣습니다. 이미 있는 폴더를 만나면 그 위도 있으므로 멈춥니다. */
    private void addFolderIfAbsent(String folderPath) {
        String path = folderPath;
        while (!FolderPaths.ROOT.equals(path)) {
            int inserted = folderRepository.insertIfAbsent(path, FolderPaths.parentOf(path));
            if (inserted == 0) {
                return;
            }
            path = FolderPaths.parentOf(path);
        }
    }

    /** "폴더 안의 하위 폴더들" LIKE 패턴: "/a/사진" → "/a/사진/%" (특수문자 %, _ 는 보통 글자로) */
    private static String childrenPattern(String folderPath) {
        String escaped = folderPath.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return escaped + "/%";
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
