/**
 * [폴더 권한 모듈]
 * "이 사람이 이 폴더에서 이 일을 해도 되나"를 답합니다. 허용한 것만 되고 나머지는 막힙니다.
 * 권한을 정하는 일은 관리자 서버(admin-api)가 합니다. 이 모듈은 읽고 확인하기만 합니다.
 *
 * 다른 모듈에 공개하는 것 (이 패키지 바로 아래):
 *   - FolderAccess    : 확인하는 창구. 파일을 다루는 유스케이스는 모두 맨 먼저 이것을 부릅니다.
 *   - AllowedFolders  : 한 사람에게 허용된 폴더들 (목록을 거를 때)
 *   - FolderAction    : 보기·내려받기, 올리기, 옮기기·삭제
 *   - FolderAccessDeniedException : 권한 없음 → 403
 *
 * 안쪽 구조 (헥사고날):
 *   application/              FolderAccessService + 포트 정의
 *   adapter/in/web/           권한 없음 → 403 응답
 *   adapter/out/persistence/  DB 에서 읽기
 */
@ApplicationModule(displayName = "폴더 권한", allowedDependencies = {"common"})
package com.ftpupdater.api.permission;

import org.springframework.modulith.ApplicationModule;
