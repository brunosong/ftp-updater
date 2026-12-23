package com.ftpupdater.admin.permission.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 권한 API 의 요청 본문(JSON)들. 하나하나가 작아서 한 파일에 모았습니다.
 */
final class PermissionRequests {

    /** 폴더 경로 규칙. api 서버의 FilePathRules.FOLDER_PATH 와 같아야 합니다. ("/" 또는 "/images/banner", 끝에 / 없이) */
    private static final String FOLDER_PATH = "^/((?!\\.\\.?(/|$))[^/\\\\]+(/(?!\\.\\.?(/|$))[^/\\\\]+)*)?$";

    private PermissionRequests() {
    }

    /** 그룹이나 폴더 권한을 만들 때와 이름을 바꿀 때 */
    record Name(
            @NotBlank(message = "이름을 입력하세요.")
            @Size(max = 50, message = "이름은 50자까지입니다.")
            String name) {
    }

    /** 둘 다 적어야 합니다. 하나가 빠졌을 때 "막음"으로 짐작하지 않게 */
    record UploadModes(@NotNull Boolean allowNormal, @NotNull Boolean allowTranscoding) {
    }

    record Member(@NotBlank(message = "아이디를 입력하세요.") String username) {
    }

    /** 그룹에 권한을 주거나 뺄 때 */
    record Grant(@NotNull(message = "폴더 권한을 고르세요.") Long permissionId) {
    }

    /** 권한에 폴더를 넣거나 할 수 있는 일을 바꿀 때 */
    record Folder(
            @NotNull(message = "폴더 경로를 입력하세요.")
            @Size(max = 500, message = "폴더 경로는 500자까지입니다.")
            @Pattern(regexp = FOLDER_PATH, message = "폴더 경로는 /images/banner 같은 모양이어야 합니다. (맨 위는 /)")
            String folderPath,
            boolean canUpload,
            boolean canChange) {
    }

    /** 권한에서 폴더를 삭제할 때. 어느 폴더인지만 받습니다. (Folder 로 받으면 canUpload 가 없다고 거절됨) */
    record FolderToRemove(
            @NotNull(message = "폴더 경로를 입력하세요.")
            @Size(max = 500, message = "폴더 경로는 500자까지입니다.")
            @Pattern(regexp = FOLDER_PATH, message = "폴더 경로는 /images/banner 같은 모양이어야 합니다. (맨 위는 /)")
            String folderPath) {
    }
}
