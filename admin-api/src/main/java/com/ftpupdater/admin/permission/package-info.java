/**
 * [권한 모듈]
 * 그룹을 만들고, 그룹에 사람과 폴더를 넣습니다. 그룹에 허용된 폴더(와 그 아래)만 그 그룹 사람들이 쓸 수 있습니다.
 * 정하기만 합니다. 파일 요청을 막는 일은 api 서버의 permission 모듈이 같은 표를 읽어서 합니다.
 *
 * 안쪽 구조 (헥사고날):
 *   domain/                   그룹, 그룹의 사람·폴더, 변경 기록
 *   application/              ManagePermissionService(바꾸기 + 기록), BrowsePermissionService(보기) + 포트 정의
 *   adapter/in/web/           HTTP 요청 → 유스케이스
 *   adapter/out/persistence/  DB
 */
@ApplicationModule(displayName = "권한 (그룹·폴더)", allowedDependencies = {"common"})
package com.ftpupdater.admin.permission;

import org.springframework.modulith.ApplicationModule;
