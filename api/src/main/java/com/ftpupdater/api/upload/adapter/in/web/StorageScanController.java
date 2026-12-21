package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.application.port.in.StorageScanUseCase;
import com.ftpupdater.api.upload.domain.ScanKind;
import com.ftpupdater.api.upload.domain.StorageMismatch;
import com.ftpupdater.api.upload.domain.StorageScan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * [입력 어댑터] 저장소 점검 HTTP API. 관리자만 부를 수 있습니다. (SecurityConfig 가 /api/admin/** 을 막음)
 *
 *   POST /api/admin/storage-scans  { "kind": "IMPORT" }      시작 (IMPORT 초기 가져오기, RECONCILE 대사)
 *        → 202 와 작업. 실제로 훑는 일은 뒤에서 조금씩 하므로 바로 돌아옵니다.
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
        StorageScan scan = storageScanUseCase.start(request.kind(), jwt.getSubject());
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

    /** 시작 요청 */
    record StartScanRequest(@NotNull(message = "kind(IMPORT 또는 RECONCILE)가 필요합니다.") ScanKind kind) {
    }

    /** 작업 응답. 진행 위치(어디까지 봤나)도 함께 보여줍니다. */
    record StorageScanResponse(long id, String kind, String startedBy, Instant startedAt, String status,
                               String phase, Instant finishedAt, String currentPosition,
                               long scannedCount, long importedCount, long mismatchCount,
                               int failureCount, String lastError) {

        static StorageScanResponse from(StorageScan scan) {
            return new StorageScanResponse(scan.id(), scan.kind().name(), scan.startedBy(), scan.startedAt(),
                    scan.status().name(), scan.phase().name(), scan.finishedAt(), currentPositionOf(scan),
                    scan.scannedCount(), scan.importedCount(), scan.mismatchCount(),
                    scan.failureCount(), scan.lastError());
        }

        /** 사람이 읽을 "지금 보는 곳". 1단계는 저장소 키, 2단계는 목록의 폴더 */
        private static String currentPositionOf(StorageScan scan) {
            if (scan.listFolderPath() != null) {
                return scan.listFolderPath();
            }
            return scan.storagePosition();
        }
    }
}
