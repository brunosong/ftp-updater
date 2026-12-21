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

    private static final int MAX_FILE_NAME_LENGTH = 255; // stored_file.file_name 칸 길이

    /** 이 프로그램의 폴더·파일 이름 규칙에 맞나 (FolderPaths 의 규칙 + 칸 길이) */
    public boolean hasSupportedName() {
        if (fileName.length() > MAX_FILE_NAME_LENGTH || !FolderPaths.isSupportedName(fileName)) {
            return false;
        }
        return FolderPaths.isSupported(folderPath);
    }
}
