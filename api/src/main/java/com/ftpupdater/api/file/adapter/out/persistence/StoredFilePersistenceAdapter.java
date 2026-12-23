package com.ftpupdater.api.file.adapter.out.persistence;

import com.ftpupdater.api.file.FolderPaths;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.application.port.in.FolderSummary;
import com.ftpupdater.api.file.application.port.out.FileCountPort;
import com.ftpupdater.api.file.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.file.application.port.out.SaveStoredFilePort;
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
import java.util.TreeMap;

/**
 * [출력 어댑터] 파일 목록 포트(LoadStoredFilePort, SaveStoredFilePort)와 파일 수 포트(FileCountPort)를 JPA로 구현합니다.
 * 파일을 넣고 빼고 옮길 때 폴더에 적어 둔 파일 수(stored_folder.file_count)도 같은 트랜잭션에서 고칩니다.
 * 도메인 StoredFile ↔ DB용 StoredFileJpaEntity 를 서로 바꿔주는 일도 여기서 합니다.
 */
@Component
class StoredFilePersistenceAdapter implements LoadStoredFilePort, SaveStoredFilePort, FileCountPort {

    private final StoredFileJpaRepository fileRepository;
    private final StoredFolderJpaRepository folderRepository;

    StoredFilePersistenceAdapter(StoredFileJpaRepository fileRepository, StoredFolderJpaRepository folderRepository) {
        this.fileRepository = fileRepository;
        this.folderRepository = folderRepository;
    }

    // ═════════════════════════ 읽기 ═════════════════════════

    @Override
    public List<FolderSummary> findChildFolders(String parentPath, String afterName, int size) {
        return toSummaries(folderRepository.findChildren(parentPath, afterNameOrFirst(afterName), size));
    }

    @Override
    public List<FolderSummary> findChildFoldersNamed(String parentPath, Set<String> names, String afterName, int size) {
        if (names.isEmpty()) {
            return List.of();
        }
        return toSummaries(folderRepository.findChildrenNamed(parentPath, names, afterNameOrFirst(afterName), size));
    }

    /** 처음(null)이면 "". 모든 이름이 "" 보다 뒤라서 첫 폴더부터 나옵니다. */
    private static String afterNameOrFirst(String afterName) {
        return afterName == null ? "" : afterName;
    }

    private static List<FolderSummary> toSummaries(List<StoredFolderJpaRepository.ChildFolderRow> rows) {
        List<FolderSummary> folders = new ArrayList<>();
        for (StoredFolderJpaRepository.ChildFolderRow row : rows) {
            folders.add(new FolderSummary(row.getPath(), FolderPaths.nameOf(row.getPath()), row.getFileCount(), row.getHasChildren()));
        }
        return folders;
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
        addFolderIfAbsent(file.folderPath());

        Optional<StoredFileJpaEntity> existing = fileRepository.findByFolderPathAndFileName(file.folderPath(), file.fileName());
        StoredFileJpaEntity entity = existing.orElse(new StoredFileJpaEntity(file.folderPath(), file.fileName()));
        entity.update(file.fileSize(), file.modifiedAt(), file.uploadedBy());
        fileRepository.save(entity);

        if (existing.isEmpty()) { // 덮어쓰기면 파일 수는 그대로
            folderRepository.addToFileCount(file.folderPath(), 1);
        }
    }

    @Override
    @Transactional
    public boolean deleteFile(String folderPath, String fileName) {
        boolean deleted = fileRepository.deleteFile(folderPath, fileName) == 1;
        if (deleted) {
            folderRepository.addToFileCount(folderPath, -1);
        }
        return deleted;
    }

    @Override
    @Transactional
    public void moveFile(String folderPath, String fileName, String targetFolderPath) {
        addFolderIfAbsent(targetFolderPath);
        boolean moved = fileRepository.moveFile(folderPath, fileName, targetFolderPath) == 1;
        if (!moved) {
            return;
        }

        // 두 폴더 줄을 언제나 경로순으로 고칩니다. A→B 와 B→A 를 동시에 옮길 때 서로를 기다리다 멈추지 않게
        Map<String, Integer> changes = new TreeMap<>();
        changes.put(folderPath, -1);
        changes.put(targetFolderPath, 1);
        addToFileCounts(changes);
    }

    /** 폴더마다 파일 수에 더합니다. 순서는 changes 의 순서(경로순) */
    private void addToFileCounts(Map<String, Integer> changes) {
        for (Map.Entry<String, Integer> change : changes.entrySet()) {
            folderRepository.addToFileCount(change.getKey(), change.getValue());
        }
    }

    /**
     * 폴더를 통째로 옮깁니다. 한 트랜잭션이라 중간에 실패하면 하나도 바뀌지 않습니다.
     * 예) "/a/사진" → "/b/사진" 이면 "/a/사진/2026" 폴더는 "/b/사진/2026" 이 되고, 그 안의 파일도 따라갑니다.
     * 폴더 줄이 통째로 옮겨지므로 파일 수는 고칠 것이 없습니다.
     */
    @Override
    @Transactional
    public void moveFolder(String folderPath, String newFolderPath) {
        addFolderIfAbsent(FolderPaths.parentOf(newFolderPath));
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
        Map<String, Integer> addedByFolder = new TreeMap<>(); // 폴더 경로순 (이유는 moveFile 참고)
        int addedCount = 0;
        for (StoredFile file : files) {
            if (checkedFolders.add(file.folderPath())) {
                addFolderIfAbsent(file.folderPath());
            }
            int added = fileRepository.insertIfAbsent(file.folderPath(), file.fileName(), file.fileSize(), file.modifiedAt());
            if (added == 1) {
                addedCount++;
                addedByFolder.merge(file.folderPath(), 1, Integer::sum);
            }
        }
        addToFileCounts(addedByFolder);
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

    // ═════════════════════════ 파일 수 바로잡기 ═════════════════════════

    @Override
    @Transactional(readOnly = true)
    public List<FileCountCheck> compareFileCounts(String afterPath, int size) {
        List<FileCountCheck> checks = new ArrayList<>();
        for (StoredFolderJpaRepository.FileCountRow row : folderRepository.compareFileCounts(afterPath, size)) {
            checks.add(new FileCountCheck(row.getPath(), row.getSavedCount(), row.getRealCount()));
        }
        return checks;
    }

    /**
     * 먼저 폴더 줄을 잠그고, 그다음 쿼리로 셉니다. 한 쿼리로 하면 안 됩니다.
     * 잠그기를 기다리는 사이에 끝난 올리기를 못 보고 세어서, 그 수만큼 다시 틀릴 수 있습니다.
     */
    @Override
    @Transactional
    public void recountFiles(String folderPath) {
        if (folderRepository.lockByPath(folderPath).isPresent()) {
            folderRepository.recountFiles(folderPath);
        }
    }

    private static StoredFile toDomain(StoredFileJpaEntity entity) {
        return new StoredFile(entity.getFolderPath(), entity.getFileName(), entity.getFileSize(),
                entity.getModifiedAt(), entity.getUploadedBy());
    }
}
