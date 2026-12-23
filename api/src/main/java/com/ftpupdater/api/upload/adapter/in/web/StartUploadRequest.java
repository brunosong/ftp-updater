package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.file.FilePathRules;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * 올리기 시작 요청 (POST /api/uploads 의 본문 JSON)
 *
 * @param folderPath 올릴 폴더 (예: /배포)
 * @param fileName   파일 이름
 * @param fileSize   파일 크기 (바이트). 허가증 주소에 서명으로 묶여서, 다른 크기는 저장소가 받지 않습니다.
 */
record StartUploadRequest(
        @NotNull @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
        String folderPath,
        @NotNull @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
        String fileName,
        @NotNull @PositiveOrZero
        Long fileSize) {
}
