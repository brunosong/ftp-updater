package com.ftpupdater.api.upload.application.port.in;

import java.time.Instant;

/**
 * 업로드 기록 검색 조건. 값이 null 인 조건은 쓰지 않습니다.
 *
 * @param username   이 사람이 올린 것만 (정확히 일치)
 * @param folderPath 이 폴더와 그 하위 폴더에 올린 것만 (예: /images 면 /images/banner 도 포함)
 * @param fileName   파일 이름에 이 글자가 들어간 것만
 * @param from       이 시각 이후에 시작한 것만 (포함)
 * @param to         이 시각 이전에 시작한 것만 (미포함)
 * @param beforeId   이 번호보다 작은 것만 (다음 페이지를 불러올 때: 지난 목록의 마지막 번호)
 * @param size       한 번에 가져올 개수
 */
public record UploadSearchCondition(
        String username,
        String folderPath,
        String fileName,
        Instant from,
        Instant to,
        Long beforeId,
        int size) {
}
