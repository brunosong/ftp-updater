package com.ftpupdater.admin.permission.domain;

import java.time.Instant;

/**
 * [도메인] 폴더 권한. "이 폴더들에서 이 일을 해도 된다"에 이름을 붙인 것입니다. (예: 영상 폴더 올리기)
 * 어느 그룹이 쓰는지는 모릅니다. 그룹이 골라서 갖고, 권한을 고치면 그 권한을 가진 모든 그룹에 적용됩니다.
 *
 * @param allowNormal      이 권한의 폴더에 일반 접속으로 올릴 수 있는지 (저장소로 바로. 동영상 변환 안 됨)
 * @param allowTranscoding 이 권한의 폴더에 트랜스코딩 접속으로 올릴 수 있는지 (업체 FTP 로. 동영상 변환 됨)
 */
public record FolderPermission(long id, String name, Instant createdAt, boolean allowNormal, boolean allowTranscoding) {
}
