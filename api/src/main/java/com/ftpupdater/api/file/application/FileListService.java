package com.ftpupdater.api.file.application;

import com.ftpupdater.api.permission.FolderAccessDeniedException;
import com.ftpupdater.api.permission.AllowedFolders;
import com.ftpupdater.api.permission.FolderAction;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.file.FolderPaths;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.application.port.in.BrowseFilesUseCase;
import com.ftpupdater.api.file.application.port.in.FolderSummary;
import com.ftpupdater.api.file.application.port.out.LoadStoredFilePort;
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
 * 허용된 폴더만 보여줍니다. 허용된 폴더로 가는 길에 있는 폴더는 트리에만 보이고 안의 파일은 보이지 않습니다.
 * 올리기·삭제를 할 때마다 다른 서비스(UploadFileService, DeleteFileService)가 이 목록을 고칩니다.
 */
@Service
class FileListService implements BrowseFilesUseCase {

    /** 파일 목록 한 번에 돌려주는 최대 개수 */
    private static final int MAX_PAGE_SIZE = 500;

    private final LoadStoredFilePort loadPort;
    private final FolderAccess folderAccess;

    FileListService(LoadStoredFilePort loadPort, FolderAccess folderAccess) {
        this.loadPort = loadPort;
        this.folderAccess = folderAccess;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FolderSummary> listChildFolders(String username, String parentPath) {
        AllowedFolders allowedFolders = folderAccess.allowedFoldersOf(username);
        List<String> childPaths = new ArrayList<>();
        for (String path : loadPort.findChildFolderPaths(parentPath)) {
            if (allowedFolders.allows(path, FolderAction.VIEW) || allowedFolders.isOnTheWay(path)) {
                childPaths.add(path);
            }
        }
        if (childPaths.isEmpty()) {
            return List.of();
        }

        // 폴더마다 따로 묻지 않고, 파일 수와 하위 폴더 여부를 한 번에 가져옵니다.
        Map<String, Long> fileCounts = loadPort.countFilesByFolder(childPaths);
        Set<String> foldersWithChildren = loadPort.findFoldersHavingChildren(childPaths);

        List<FolderSummary> folders = new ArrayList<>();
        for (String path : childPaths) {
            long fileCount = 0; // 지나가는 길인 폴더는 파일 수도 알려주지 않음
            if (allowedFolders.allows(path, FolderAction.VIEW)) {
                fileCount = fileCounts.getOrDefault(path, 0L);
            }
            boolean hasChildren = foldersWithChildren.contains(path);
            folders.add(new FolderSummary(path, FolderPaths.nameOf(path), fileCount, hasChildren));
        }
        return folders;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StoredFile> listFiles(String username, String folderPath, String afterName, int size) {
        AllowedFolders allowedFolders = folderAccess.allowedFoldersOf(username);
        if (!allowedFolders.allows(folderPath, FolderAction.VIEW)) {
            if (allowedFolders.isOnTheWay(folderPath) || FolderPaths.ROOT.equals(folderPath)) {
                return List.of(); // 트리에서 지나갈 뿐인 폴더. 오류 대신 빈 목록
            }
            throw new FolderAccessDeniedException(folderPath, FolderAction.VIEW);
        }
        int limitedSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        return loadPort.findFiles(folderPath, afterName, limitedSize);
    }
}
