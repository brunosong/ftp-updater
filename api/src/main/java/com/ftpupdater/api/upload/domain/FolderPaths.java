package com.ftpupdater.api.upload.domain;

/**
 * 폴더 경로 글자를 다루는 규칙. 경로는 항상 "/" 로 시작하고 끝에 "/" 가 없습니다.
 *   맨 위 폴더 : "/"
 *   그 아래    : "/images", "/images/banner"
 */
public final class FolderPaths {

    public static final String ROOT = "/";

    /** stored_folder.path, stored_file.folder_path 칸 길이 */
    public static final int MAX_FOLDER_PATH_LENGTH = 500;

    private FolderPaths() {
    }

    /** 상위 폴더: "/images/banner" → "/images", "/images" → "/" */
    public static String parentOf(String folderPath) {
        int lastSlash = folderPath.lastIndexOf('/');
        if (lastSlash <= 0) {
            return ROOT;
        }
        return folderPath.substring(0, lastSlash);
    }

    /** 폴더 이름: "/images/banner" → "banner" */
    public static String nameOf(String folderPath) {
        return folderPath.substring(folderPath.lastIndexOf('/') + 1);
    }

    /** folderPath 가 parentPath 자신이거나 그 아래 폴더인지: ("/a/b", "/a") → true, ("/ab", "/a") → false */
    public static boolean isSameOrInside(String folderPath, String parentPath) {
        if (ROOT.equals(parentPath)) {
            return true;
        }
        return folderPath.equals(parentPath) || folderPath.startsWith(parentPath + "/");
    }

    /**
     * 폴더를 옮겼을 때 그 안의 폴더 경로가 어떻게 바뀌는지.
     * 예) "/a/사진" 을 "/b/사진" 으로 옮기면: "/a/사진/2026" → "/b/사진/2026"
     */
    public static String replaceStart(String folderPath, String oldStart, String newStart) {
        return newStart + folderPath.substring(oldStart.length());
    }

    /**
     * 이 프로그램의 폴더 경로 규칙에 맞나. (올리기 요청 검사 FilePathRules 와 같은 규칙)
     * 저장소는 이름에 아무 글자나 허락하지만(예: "a//b", "..", "\\"), 목록에는 규칙에 맞는 것만 넣습니다.
     */
    public static boolean isSupported(String folderPath) {
        if (ROOT.equals(folderPath)) {
            return true;
        }
        if (folderPath.length() > MAX_FOLDER_PATH_LENGTH || !folderPath.startsWith("/")) {
            return false;
        }
        // "/배포/2026" → ["배포", "2026"]. 빈 칸("//"나 끝의 "/")이 있으면 -1 덕분에 "" 로 남아 걸러집니다.
        for (String folderName : folderPath.substring(1).split("/", -1)) {
            if (!isSupportedName(folderName)) {
                return false;
            }
        }
        return true;
    }

    /** 폴더 이름 하나, 파일 이름 하나: 비어 있지 않고, "." ".." 가 아니고, \ 가 없음 */
    public static boolean isSupportedName(String name) {
        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            return false;
        }
        return !name.contains("\\");
    }

    /** 하위 폴더 경로: ("/", "images") → "/images", ("/images", "banner") → "/images/banner" */
    public static String child(String folderPath, String childName) {
        if (ROOT.equals(folderPath)) {
            return ROOT + childName;
        }
        return folderPath + "/" + childName;
    }
}
