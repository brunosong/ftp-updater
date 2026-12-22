package com.ftpupdater.api.upload.application.port.in;

import com.ftpupdater.api.upload.domain.FileAction;

import java.time.Instant;

/**
 * 기록 검색 조건. 기간(from, to)은 꼭 있어야 하고 최대 한 달입니다. 다른 조건은 null 이면 쓰지 않습니다.
 *
 * @param username   이 사람이 한 것만 (정확히 일치)
 * @param folderPath 이 폴더와 그 하위 폴더의 것만 (예: /images 면 /images/banner 도 포함)
 * @param fileName   파일 이름에 이 글자가 들어간 것만
 * @param action     이 작업만 (예: DOWNLOAD 면 내려받기 기록만)
 * @param from       이 시각 이후 (포함)
 * @param to         이 시각 이전 (미포함)
 * @param before     이 기록 다음부터 (첫 페이지면 null)
 * @param size       한 번에 가져올 개수
 */
public record FileRecordSearchCondition(
        String username,
        String folderPath,
        String fileName,
        FileAction action,
        Instant from,
        Instant to,
        FileRecordPosition before,
        int size) {
}
