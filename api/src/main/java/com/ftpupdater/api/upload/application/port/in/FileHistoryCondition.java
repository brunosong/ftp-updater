package com.ftpupdater.api.upload.application.port.in;

/**
 * 파일 하나의 이력 조건. 기간 없이 처음부터 끝까지 봅니다.
 *
 * @param username   이 사람이 한 것만. null 이면 모든 사람 (관리자만)
 * @param folderPath 파일이 있는(있던) 폴더 (정확히 일치)
 * @param fileName   파일 이름 (정확히 일치)
 * @param before     이 기록 다음부터 (첫 페이지면 null)
 * @param size       한 번에 가져올 개수
 */
public record FileHistoryCondition(
        String username,
        String folderPath,
        String fileName,
        FileRecordPosition before,
        int size) {
}
