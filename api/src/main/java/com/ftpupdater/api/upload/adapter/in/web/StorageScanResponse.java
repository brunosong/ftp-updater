package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.domain.StorageScan;

import java.time.Instant;

/**
 * 저장소 점검 작업 응답 (관리자 페이지, 데스크톱 프로그램의 [이 폴더 불러오기]).
 * 진행 위치(어디까지 봤나)도 함께 보여줍니다. folderPath 가 null 이면 저장소 전체.
 */
record StorageScanResponse(long id, String kind, String folderPath, String startedBy, Instant startedAt, String status,
                           String phase, Instant finishedAt, String currentPosition,
                           long scannedCount, long importedCount, long mismatchCount,
                           int failureCount, String lastError) {

    static StorageScanResponse from(StorageScan scan) {
        return new StorageScanResponse(scan.id(), scan.kind().name(), scan.folderPath(), scan.startedBy(), scan.startedAt(),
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
