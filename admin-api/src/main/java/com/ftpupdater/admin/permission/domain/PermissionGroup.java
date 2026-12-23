package com.ftpupdater.admin.permission.domain;

import java.time.Instant;

/**
 * [도메인] 그룹. 사람과 허용 폴더를 묶습니다.
 *
 * @param allowNormal      이 그룹의 폴더에 일반 접속으로 올릴 수 있는지 (저장소로 바로. 동영상 변환 안 됨)
 * @param allowTranscoding 이 그룹의 폴더에 트랜스코딩 접속으로 올릴 수 있는지 (업체 FTP 로. 동영상 변환 됨)
 */
public record PermissionGroup(long id, String name, Instant createdAt, boolean allowNormal, boolean allowTranscoding) {
}
