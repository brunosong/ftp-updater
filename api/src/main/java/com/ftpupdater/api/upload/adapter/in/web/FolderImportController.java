package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.file.FilePathRules;
import com.ftpupdater.api.upload.application.port.in.StorageScanUseCase;
import com.ftpupdater.api.upload.domain.ScanKind;
import com.ftpupdater.api.upload.domain.StorageScan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * [입력 어댑터] 데스크톱 프로그램의 [폴더 갱신]. 로그인한 사람 누구나 부를 수 있습니다.
 *
 *   POST /api/folders/import  { "folderPath": "/배포" }
 *     → 저장소의 그 폴더 바로 안을 보고, 목록에 없는 파일과 하위 폴더를 목록에 넣습니다. (초기 가져오기를 폴더 하나만)
 *       사이버덕 같은 도구로 저장소에 직접 넣어서 화면에 안 보이는 파일을 보이게 하는 용도입니다.
 *     → 200 과 작업. 대개 이미 끝난(DONE) 모습이고 importedCount 가 새로 보이게 된 파일 수.
 *       파일이 아주 많아 다 못 끝냈으면 RUNNING. 나머지는 서버가 이어서 합니다.
 *
 * 관리자만이 아니라 누구나 쓰게 한 이유: 저장소의 파일을 바꾸지 않고, 이미 있는 목록 줄도 덮어쓰지 않으며,
 * 새로 넣은 파일은 "올린 사람 없음(기록 없음)"으로 보이고, 누가 눌렀는지는 작업 줄(storage_scan)에 남기 때문.
 * 저장소 전체 가져오기·대사는 여전히 관리자만 (/api/admin/storage-scans).
 */
@RestController
class FolderImportController {

    private final StorageScanUseCase storageScanUseCase;

    FolderImportController(StorageScanUseCase storageScanUseCase) {
        this.storageScanUseCase = storageScanUseCase;
    }

    @PostMapping("/api/folders/import")
    StorageScanResponse importFolder(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ImportFolderRequest request) {
        // "누가"는 보낸 값이 아니라 토큰에서
        StorageScan scan = storageScanUseCase.start(ScanKind.IMPORT, request.folderPath(), jwt.getSubject());
        return StorageScanResponse.from(scan);
    }

    record ImportFolderRequest(
            @NotBlank(message = "folderPath 가 필요합니다.")
            @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath) {
    }
}
