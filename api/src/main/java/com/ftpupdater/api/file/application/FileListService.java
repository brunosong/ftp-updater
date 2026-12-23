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

    /** 폴더나 파일을 한 번에 돌려주는 최대 개수 */
    private static final int MAX_PAGE_SIZE = 500;

    private final LoadStoredFilePort loadPort;
    private final FolderAccess folderAccess;

    FileListService(LoadStoredFilePort loadPort, FolderAccess folderAccess) {
        this.loadPort = loadPort;
        this.folderAccess = folderAccess;
    }

    /**
     * 볼 수 있는 폴더를 먼저 정하고 DB 에는 그 폴더만 묻습니다. 다 읽은 뒤 거르지 않는 이유:
     *   - 하위 폴더가 10만 개인데 내 것이 하나면, 10만 개를 읽고 하나만 남기게 됨
     *   - 200개씩 나눠 읽은 뒤 거르면 한 페이지가 텅 빌 수 있어서, 더 있는지 알 수 없음
     */
    @Override
    @Transactional(readOnly = true)
    public List<FolderSummary> listChildFolders(String username, String parentPath, String afterName, int size) {
        AllowedFolders allowedFolders = folderAccess.allowedFoldersOf(username);
        int limitedSize = Math.clamp(size, 1, MAX_PAGE_SIZE);

        // parentPath 를 볼 수 있으면 그 아래도 모두 볼 수 있음
        if (allowedFolders.allows(parentPath, FolderAction.VIEW)) {
            return loadPort.findChildFolders(parentPath, afterName, limitedSize);
        }

        // 아니면 허용된 폴더 자신이나 그리로 가는 길에 있는 폴더만
        Set<String> visibleNames = allowedFolders.childNamesUnder(parentPath);
        List<FolderSummary> folders = new ArrayList<>();
        for (FolderSummary folder : loadPort.findChildFoldersNamed(parentPath, visibleNames, afterName, limitedSize)) {
            if (allowedFolders.allows(folder.path(), FolderAction.VIEW)) {
                folders.add(folder);
            } else {
                folders.add(folder.withoutFileCount()); // 지나가는 길인 폴더는 파일 수를 알려주지 않음
            }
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
