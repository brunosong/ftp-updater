package com.ftpupdater.api.file;

/**
 * 클라이언트가 보낸 폴더 경로와 파일 이름의 규칙 (요청 검사 어노테이션 @Pattern 에 씁니다).
 * 업로드, 내려받기, 삭제가 모두 같은 규칙을 씁니다.
 *
 * 이 규칙으로 "/images/../.." 처럼 저장소의 다른 곳으로 빠져나가는 경로를 막습니다.
 */
public final class FilePathRules {

    /** 파일 이름: "." ".." 이름과 / \ 글자 금지 */
    public static final String FILE_NAME = "^(?!\\.\\.?$)[^/\\\\]+$";
    public static final String FILE_NAME_MESSAGE = "파일 이름에 / 또는 \\ 를 쓰거나 . .. 만으로 지을 수 없습니다.";

    /** 폴더 경로: "/" 또는 "/images" 또는 "/images/banner" (끝에 / 없이). 각 폴더 이름이 "." 이나 ".." 이면 안 됨 */
    public static final String FOLDER_PATH = "^/((?!\\.\\.?(/|$))[^/\\\\]+(/(?!\\.\\.?(/|$))[^/\\\\]+)*)?$";
    public static final String FOLDER_PATH_MESSAGE = "폴더 경로는 /images/banner 같은 모양이어야 합니다. (. 이나 .. 폴더는 쓸 수 없음)";

    private FilePathRules() {
    }
}
