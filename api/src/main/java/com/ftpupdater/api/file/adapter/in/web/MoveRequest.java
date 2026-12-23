package com.ftpupdater.api.file.adapter.in.web;

import com.ftpupdater.api.file.FilePathRules;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * POST /api/files/move 요청 본문 (JSON).
 *
 *   파일 하나 : { "folderPath": "/a", "fileName": "계약서.pdf", "targetFolderPath": "/b" }  → /b/계약서.pdf
 *   폴더 통째 : { "folderPath": "/a/사진", "targetFolderPath": "/b" }                     → /b/사진
 *
 * @param folderPath       파일이 있는 폴더, 또는 옮길 폴더
 * @param fileName         옮길 파일 이름. 비우면(null) folderPath 폴더를 통째로 옮김
 * @param targetFolderPath 옮겨 갈 폴더
 */
record MoveRequest(
        @NotNull
        @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
        String folderPath,

        @Pattern(regexp = FilePathRules.FILE_NAME, message = FilePathRules.FILE_NAME_MESSAGE)
        String fileName,

        @NotNull
        @Pattern(regexp = FilePathRules.FOLDER_PATH, message = FilePathRules.FOLDER_PATH_MESSAGE)
        String targetFolderPath) {
}
