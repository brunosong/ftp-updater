package com.ftpupdater.api.download.adapter.in.web;

import com.ftpupdater.api.file.FilePathRules;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 내려받기 시작 요청 (POST /api/downloads 의 본문 JSON)
 *
 * @param folderPath 파일이 있는 폴더 (예: /배포)
 * @param fileName   파일 이름
 */
record StartDownloadRequest(
        @NotNull @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
        String folderPath,
        @NotNull @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
        String fileName) {
}
