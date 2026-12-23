package com.ftpupdater.admin.permission.domain;

/**
 * 변경 기록을 나눠 보는 종류. 관리자 페이지의 두 화면이 자기 것만 보여줍니다.
 * 권한을 그룹에 주고 뺀 것은 두 화면 모두에 나옵니다.
 */
public enum PermissionChangeKind {
    /** 사용자 그룹: 그룹을 만들고 이름을 바꾸고 지운 것, 사람을 넣고 뺀 것, 권한을 주고 뺀 것 */
    GROUP,
    /** 폴더 권한: 권한을 만들고 이름을 바꾸고 지운 것, 폴더와 접속을 바꾼 것, 그룹에 주고 뺀 것 */
    FOLDER
}
