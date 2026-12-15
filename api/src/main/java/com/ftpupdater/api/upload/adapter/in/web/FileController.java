package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.application.port.in.BrowseFilesUseCase;
import com.ftpupdater.api.upload.application.port.in.FolderSummary;
import com.ftpupdater.api.upload.application.port.in.SyncResult;
import com.ftpupdater.api.upload.application.port.in.SyncStorageUseCase;
import com.ftpupdater.api.upload.domain.StoredFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 폴더·파일 목록 HTTP API. 모두 로그인(토큰)이 필요합니다.
 *
 *   GET  /api/folders?parentPath=/images             하위 폴더 목록 (맨 위는 parentPath=/)
 *   GET  /api/files?folderPath=/images&afterName=&size=200   파일 목록 (이름순, 나눠서)
 *   POST /api/files/sync                             저장소(SFTP)와 목록 맞추기
 *
 * 목록은 서버 DB에서 읽습니다. 저장소에 직접 가지 않아서 빠르고 저장소에 부담이 없습니다.
 */
@RestController
class FileController {

    private final BrowseFilesUseCase browseFilesUseCase;
    private final SyncStorageUseCase syncStorageUseCase;

    FileController(BrowseFilesUseCase browseFilesUseCase, SyncStorageUseCase syncStorageUseCase) {
        this.browseFilesUseCase = browseFilesUseCase;
        this.syncStorageUseCase = syncStorageUseCase;
    }

    @GetMapping("/api/folders")
    List<FolderSummary> listFolders(@RequestParam(defaultValue = "/") String parentPath) {
        return browseFilesUseCase.listChildFolders(parentPath);
    }

    @GetMapping("/api/files")
    List<StoredFileResponse> listFiles(@RequestParam String folderPath,
                                       @RequestParam(required = false) String afterName,
                                       @RequestParam(defaultValue = "200") int size) {
        List<StoredFileResponse> responses = new ArrayList<>();
        for (StoredFile file : browseFilesUseCase.listFiles(folderPath, afterName, size)) {
            responses.add(StoredFileResponse.from(file));
        }
        return responses;
    }

    /** 저장소 전체를 훑으므로 오래 걸릴 수 있습니다. 끝나면 결과(개수)를 돌려줍니다. */
    @PostMapping("/api/files/sync")
    SyncResult sync(@AuthenticationPrincipal Jwt jwt) {
        return syncStorageUseCase.syncWithStorage(jwt.getSubject());
    }
}
