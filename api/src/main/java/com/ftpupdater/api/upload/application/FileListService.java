package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.upload.application.port.in.BrowseFilesUseCase;
import com.ftpupdater.api.upload.application.port.in.FolderSummary;
import com.ftpupdater.api.upload.application.port.out.LoadStoredFilePort;
import com.ftpupdater.api.upload.domain.FolderPaths;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [유스케이스 구현] 폴더·파일 목록 보기.
 *
 * 목록은 서버 DB(stored_file, stored_folder)에서 읽습니다.
 * 올리기·삭제를 할 때마다 다른 서비스(UploadFileService, DeleteFileService)가 이 목록을 고칩니다.
 */
@Service
class FileListService implements BrowseFilesUseCase {

    /** 파일 목록 한 번에 돌려주는 최대 개수 */
    private static final int MAX_PAGE_SIZE = 500;

    private final LoadStoredFilePort loadPort;

    FileListService(LoadStoredFilePort loadPort) {
        this.loadPort = loadPort;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FolderSummary> listChildFolders(String parentPath) {
        List<String> childPaths = loadPort.findChildFolderPaths(parentPath);
        if (childPaths.isEmpty()) {
            return List.of();
        }

        // 폴더마다 따로 묻지 않고, 파일 수와 하위 폴더 여부를 한 번에 가져옵니다.
        Map<String, Long> fileCounts = loadPort.countFilesByFolder(childPaths);
        Set<String> foldersWithChildren = loadPort.findFoldersHavingChildren(childPaths);

        List<FolderSummary> folders = new ArrayList<>();
        for (String path : childPaths) {
            long fileCount = fileCounts.getOrDefault(path, 0L);
            boolean hasChildren = foldersWithChildren.contains(path);
            folders.add(new FolderSummary(path, FolderPaths.nameOf(path), fileCount, hasChildren));
        }
        return folders;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StoredFile> listFiles(String folderPath, String afterName, int size) {
        int limitedSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        return loadPort.findFiles(folderPath, afterName, limitedSize);
    }
}
