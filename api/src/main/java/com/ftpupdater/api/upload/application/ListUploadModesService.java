package com.ftpupdater.api.upload.application;

import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.permission.FolderAccess;
import com.ftpupdater.api.upload.application.port.in.ListUploadModesUseCase;
import com.ftpupdater.api.upload.application.port.out.RelayUploadPort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * [유스케이스 구현] 고를 수 있는 접속.
 * 화면에 보여주기 위한 것입니다. 정말 막는 일은 올릴 때마다 FolderAccess.checkUpload 가 폴더와 함께 다시 확인합니다.
 */
@Service
class ListUploadModesService implements ListUploadModesUseCase {

    private final FolderAccess folderAccess;
    private final Optional<RelayUploadPort> relayUploadPort; // 업체 FTP 를 설정했을 때만 있음

    ListUploadModesService(FolderAccess folderAccess, Optional<RelayUploadPort> relayUploadPort) {
        this.folderAccess = folderAccess;
        this.relayUploadPort = relayUploadPort;
    }

    @Override
    public List<UploadMode> listFor(String username) {
        List<UploadMode> modes = new ArrayList<>(folderAccess.allowedFoldersOf(username).uploadModes());
        if (relayUploadPort.isEmpty()) {
            modes.remove(UploadMode.TRANSCODING);
        }
        return modes;
    }
}
