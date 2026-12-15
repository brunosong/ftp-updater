package com.ftpupdater.api.upload.domain;

import java.time.Instant;

/**
 * 저장소(SFTP)에 실제로 있는 파일 한 개. 파일 목록 화면의 한 줄입니다.
 *
 * @param folderPath   들어 있는 폴더 (예: /images/banner, 맨 위면 /)
 * @param fileName     파일 이름
 * @param fileSize     크기 (바이트)
 * @param modifiedAt   저장소에 적힌 마지막 수정 시각
 * @param lastUploadId 이 파일을 마지막으로 올린 업로드 기록 번호. 이 프로그램을 거치지 않고 생기거나 바뀌었으면 null
 * @param uploadedBy   마지막으로 올린 사람 이름. 기록이 없으면 null
 */
public record StoredFile(
        String folderPath,
        String fileName,
        long fileSize,
        Instant modifiedAt,
        Long lastUploadId,
        String uploadedBy) {

    /** 이 프로그램으로 올린 파일 (누가 올렸는지 압니다) */
    public static StoredFile uploaded(UploadRecord record, Instant modifiedAt) {
        return new StoredFile(record.getFolderPath(), record.getFileName(), record.getFileSize(),
                modifiedAt, record.getId(), record.getDisplayName());
    }

    /** 저장소를 훑다가 찾은 파일 (누가 올렸는지 기록이 없습니다) */
    public static StoredFile foundInStorage(String folderPath, String fileName, long fileSize, Instant modifiedAt) {
        return new StoredFile(folderPath, fileName, fileSize, modifiedAt, null, null);
    }

    /**
     * 저장소에 있는 실제 파일과 크기나 수정 시각이 다르면 true.
     * = 이 프로그램을 거치지 않고(예: 파일질라로) 바뀐 파일입니다.
     * 저장소의 시각은 초 단위까지만 있어서 초 단위로 비교합니다.
     */
    public boolean differsFrom(long actualSize, Instant actualModifiedAt) {
        if (fileSize != actualSize) {
            return true;
        }
        return modifiedAt.getEpochSecond() != actualModifiedAt.getEpochSecond();
    }
}
