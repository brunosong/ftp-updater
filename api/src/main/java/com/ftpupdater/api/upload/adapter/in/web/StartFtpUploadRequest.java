package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.file.FilePathRules;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * FTP 직접 올리기 시작 요청 (POST /api/ftp-uploads 의 본문 JSON)
 *
 * @param fileSize 파일 크기 (바이트). 저장소에 들어온 크기와 같아야 기록합니다.
 */
record StartFtpUploadRequest(
        @NotNull @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
        String folderPath,
        @NotNull @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
        String fileName,
        @NotNull @PositiveOrZero
        Long fileSize) {
}
