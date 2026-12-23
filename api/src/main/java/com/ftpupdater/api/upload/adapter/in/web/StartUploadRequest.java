package com.ftpupdater.api.upload.adapter.in.web;

import com.ftpupdater.api.common.request.UploadMode;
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
 * @param mode       어느 접속으로 올리나 (NORMAL, TRANSCODING). 빠지면 거절합니다. 짐작해서 올리면 변환이 안 된 줄 모를 수 있어서
 */
record StartUploadRequest(
        @NotNull @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
        String folderPath,
        @NotNull @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
        String fileName,
        @NotNull @PositiveOrZero
        Long fileSize,
        @NotNull(message = "접속(일반/트랜스코딩)을 골라 주세요. 프로그램이 옛 버전이면 새 버전으로 바꿔 주세요.")
        UploadMode mode) {
}
