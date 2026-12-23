package com.ftpupdater.api.permission.application;

import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.permission.AllowedFolders;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.permission.FolderAccessDeniedException;
import com.ftpupdater.api.permission.FolderAction;
import com.ftpupdater.api.permission.application.port.out.LoadAllowedFoldersPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * [유스케이스 구현] 폴더 권한 확인. (공개 입력 포트 FolderAccess)
 * 요청마다 DB 에서 읽습니다. 기억해 두면(캐시) 관리자가 권한을 뺀 뒤에도 잠시 쓸 수 있어서 기억하지 않습니다.
 */
@Service
class FolderAccessService implements FolderAccess {

    private static final Logger log = LoggerFactory.getLogger(FolderAccessService.class);

    private final LoadAllowedFoldersPort loadAllowedFoldersPort;

    FolderAccessService(LoadAllowedFoldersPort loadAllowedFoldersPort) {
        this.loadAllowedFoldersPort = loadAllowedFoldersPort;
    }

    @Override
    public void check(String username, String folderPath, FolderAction action) {
        if (!allowedFoldersOf(username).allows(folderPath, action)) {
            log.warn("폴더 권한 없음: {} 이(가) {} 에서 {}", username, folderPath, action);
            throw new FolderAccessDeniedException(folderPath, action);
        }
    }

    @Override
    public void checkUpload(String username, String folderPath, UploadMode mode) {
        AllowedFolders allowedFolders = allowedFoldersOf(username);
        if (allowedFolders.allowsUpload(folderPath, mode)) {
            return;
        }
        log.warn("폴더 권한 없음: {} 이(가) {} 에 {} 접속으로 올리기", username, folderPath, mode);
        if (allowedFolders.allows(folderPath, FolderAction.UPLOAD)) {
            throw new FolderAccessDeniedException(folderPath, mode); // 폴더는 되는데 고른 접속이 안 됨
        }
        throw new FolderAccessDeniedException(folderPath, FolderAction.UPLOAD);
    }

    @Override
    public AllowedFolders allowedFoldersOf(String username) {
        return new AllowedFolders(loadAllowedFoldersPort.findByUsername(username));
    }
}
