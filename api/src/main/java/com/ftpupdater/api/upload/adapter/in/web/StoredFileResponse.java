package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.upload.domain.StoredFile;

import java.time.Instant;

/**
 * 파일 목록 응답의 한 줄.
 * modifiedAt 은 마지막으로 올린 시각, uploadedBy 는 마지막으로 올린 사람입니다. (모르면 null)
 */
record StoredFileResponse(
        String folderPath,
        String fileName,
        long fileSize,
        Instant modifiedAt,
        String uploadedBy) {

    static StoredFileResponse from(StoredFile file) {
        return new StoredFileResponse(file.folderPath(), file.fileName(), file.fileSize(),
                file.modifiedAt(), file.uploadedBy());
    }
}
