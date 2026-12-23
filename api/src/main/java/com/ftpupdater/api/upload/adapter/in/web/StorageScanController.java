package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.file.FilePathRules;
import com.ftpupdater.api.upload.application.port.in.StorageScanUseCase;
import com.ftpupdater.api.upload.domain.ScanKind;
import com.ftpupdater.api.upload.domain.StorageMismatch;
import com.ftpupdater.api.upload.domain.StorageScan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 저장소 점검 HTTP API. 관리자만 부를 수 있습니다. (SecurityConfig 가 /api/admin/** 을 막음)
 *
 *   POST /api/admin/storage-scans  { "kind": "IMPORT", "folderPath": "/배포" }
 *        시작 (IMPORT 초기 가져오기, RECONCILE 대사). folderPath 가 없거나 비면 저장소 전체,
 *        있으면 그 폴더 바로 안(파일과 하위 폴더 이름)만.
 *        → 202 와 작업. 저장소 전체는 뒤에서 조금씩 하므로 바로 돌아옵니다. 폴더 하나는 첫 조각을 마치고 돌아옵니다.
 *   GET  /api/admin/storage-scans                            최근 작업들 (진행 상황 보기)
 *   GET  /api/admin/storage-scans/{scanId}                   작업 하나
 *   GET  /api/admin/storage-scans/{scanId}/mismatches?afterId=123&size=100
 *        찾은 어긋난 곳. 번호순. 다음 쪽은 지난 결과의 마지막 id 를 afterId 로.
 */
@RestController
class StorageScanController {

    private final StorageScanUseCase storageScanUseCase;

    StorageScanController(StorageScanUseCase storageScanUseCase) {
        this.storageScanUseCase = storageScanUseCase;
    }

    @PostMapping("/api/admin/storage-scans")
    @ResponseStatus(HttpStatus.ACCEPTED)
    StorageScanResponse start(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody StartScanRequest request) {
        // "누가"는 보낸 값이 아니라 토큰에서
        StorageScan scan = storageScanUseCase.start(request.kind(), emptyToNull(request.folderPath()), jwt.getSubject());
        return StorageScanResponse.from(scan);
    }

    @GetMapping("/api/admin/storage-scans")
    List<StorageScanResponse> findRecent() {
        List<StorageScanResponse> responses = new ArrayList<>();
        for (StorageScan scan : storageScanUseCase.findRecent()) {
            responses.add(StorageScanResponse.from(scan));
        }
        return responses;
    }

    @GetMapping("/api/admin/storage-scans/{scanId}")
    StorageScanResponse find(@PathVariable long scanId) {
        return StorageScanResponse.from(storageScanUseCase.find(scanId));
    }

    @GetMapping("/api/admin/storage-scans/{scanId}/mismatches")
    List<StorageMismatch> findMismatches(@PathVariable long scanId,
                                         @RequestParam(required = false) Long afterId,
                                         @RequestParam(defaultValue = "100") int size) {
        return storageScanUseCase.findMismatches(scanId, afterId, size);
    }

    /** 시작 요청. folderPath 는 비워도 됨 (= 저장소 전체) */
    record StartScanRequest(
            @NotNull(message = "kind(IMPORT 또는 RECONCILE)가 필요합니다.") ScanKind kind,
            @Pattern(regexp = "^$|" + FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
            String folderPath) {
    }

    /** 폴더 칸이 비어 있으면 null (= 저장소 전체) */
    private static String emptyToNull(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text;
    }
}
