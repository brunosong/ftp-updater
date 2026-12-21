package com.ftpupdater.api.upload.domain;

import java.time.Instant;

/**
 * [도메인] 저장소를 훑을 때 본 파일 하나.
 *
 * @param folderPath   폴더 (예: /배포, 맨 위면 /)
 * @param fileName     파일 이름
 * @param rawName      저장소 안의 원래 이름 (이름을 쓸 수 없을 때 알림에 보여주는 용도)
 * @param fileSize     크기 (바이트)
 * @param lastModified 저장소에 마지막으로 쓰인 시각
 */
public record StorageEntry(String folderPath, String fileName, String rawName, long fileSize, Instant lastModified) {

    private static final int MAX_FILE_NAME_LENGTH = 255;   // stored_file.file_name 칸 길이
    private static final int MAX_FOLDER_PATH_LENGTH = 500; // stored_file.folder_path 칸 길이

    /**
     * 이 프로그램의 폴더·파일 이름 규칙에 맞나. (올리기 요청 검사 FilePathRules 와 같은 규칙)
     * 저장소는 이름에 아무 글자나 허락하지만(예: "a//b", "..", "\"), 목록에는 규칙에 맞는 것만 넣습니다.
     */
    public boolean hasSupportedName() {
        if (fileName.length() > MAX_FILE_NAME_LENGTH || folderPath.length() > MAX_FOLDER_PATH_LENGTH) {
            return false;
        }
        if (!isSupportedPart(fileName)) {
            return false;
        }
        if (FolderPaths.ROOT.equals(folderPath)) {
            return true;
        }
        if (!folderPath.startsWith("/")) {
            return false;
        }
        // "/배포/2026" → ["배포", "2026"]. 빈 칸("//"나 끝의 "/")이 있으면 -1 덕분에 "" 로 남아 걸러집니다.
        for (String folderName : folderPath.substring(1).split("/", -1)) {
            if (!isSupportedPart(folderName)) {
                return false;
            }
        }
        return true;
    }

    /** 폴더 이름 하나, 파일 이름 하나: 비어 있지 않고, "." ".." 가 아니고, \ 가 없음 */
    private static boolean isSupportedPart(String name) {
        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            return false;
        }
        return !name.contains("\\");
    }
}
