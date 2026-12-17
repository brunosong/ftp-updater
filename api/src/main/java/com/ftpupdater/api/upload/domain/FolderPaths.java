package com.ftpupdater.api.upload.domain;

/**
 * 폴더 경로 글자를 다루는 규칙. 경로는 항상 "/" 로 시작하고 끝에 "/" 가 없습니다.
 *   맨 위 폴더 : "/"
 *   그 아래    : "/images", "/images/banner"
 */
public final class FolderPaths {

    public static final String ROOT = "/";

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

    /** 하위 폴더 경로: ("/", "images") → "/images", ("/images", "banner") → "/images/banner" */
    public static String child(String folderPath, String childName) {
        if (ROOT.equals(folderPath)) {
            return ROOT + childName;
        }
        return folderPath + "/" + childName;
    }
}
