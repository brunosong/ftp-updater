package com.ftpupdater.api.upload.application.port.out;

import java.time.Instant;

/**
 * 저장소에 지금 있는 파일의 상태. 두 번 보고 비교해서 "그 사이에 파일이 바뀌었나"를 알아냅니다.
 *
 * @param fileSize     크기 (바이트)
 * @param contentTag   저장소가 내용마다 붙이는 표 (S3 의 ETag). 내용이 바뀌면 달라짐
 * @param lastModified 마지막으로 바뀐 시각 (UTC)
 */
public record StorageFileState(long fileSize, String contentTag, Instant lastModified) {
}
