package com.ftpupdater.api.upload.domain;

import java.time.Instant;

/**
 * [도메인] 서버(저장소)에 있는 파일 한 개. 파일 목록 화면의 한 줄입니다.
 * 목록은 저장소에 직접 묻지 않고 DB에 적어 둔 이 값을 보여줍니다.
 *
 * @param folderPath 들어 있는 폴더 (예: /images/banner, 맨 위면 /)
 * @param fileName   파일 이름
 * @param fileSize   크기 (바이트)
 * @param modifiedAt 마지막으로 올린 시각 (서버 시각)
 * @param uploadedBy 마지막으로 올린 사람 이름. 모르면 null (이 프로그램을 거치지 않고 생긴 파일)
 */
public record StoredFile(
        String folderPath,
        String fileName,
        long fileSize,
        Instant modifiedAt,
        String uploadedBy) {
}
