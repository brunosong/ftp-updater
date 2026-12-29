package com.ftpupdater.admin.common.request;

/**
 * 화면에서 받은 폴더 경로가 지켜야 하는 모양. api 서버의 FilePathRules.FOLDER_PATH 와 같아야 합니다.
 */
public final class FolderPathRule {

    /** "/" 또는 "/images/banner" (끝에 / 없이) */
    public static final String PATTERN = "^/((?!\\.\\.?(/|$))[^/\\\\]+(/(?!\\.\\.?(/|$))[^/\\\\]+)*)?$";

    public static final String MESSAGE = "폴더 경로는 /images/banner 같은 모양이어야 합니다. (맨 위는 /)";

    private FolderPathRule() {
    }
}
