package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.domain.StoredFile;

import java.time.Instant;

/**
 * 파일 목록 응답의 한 줄.
 * uploadedBy, lastUploadId 가 null 이면 이 프로그램을 거치지 않고 생기거나 바뀐 파일입니다. (누가 했는지 기록 없음)
 */
record StoredFileResponse(
        String folderPath,
        String fileName,
        long fileSize,
        Instant modifiedAt,
        Long lastUploadId,
        String uploadedBy) {

    static StoredFileResponse from(StoredFile file) {
        return new StoredFileResponse(file.folderPath(), file.fileName(), file.fileSize(),
                file.modifiedAt(), file.lastUploadId(), file.uploadedBy());
    }
}
