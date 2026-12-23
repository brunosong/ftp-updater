package com.ftpupdater.admin.user.domain;

/** 계정을 어떻게 바꿨는지 */
public enum UserChangeAction {
    /** 일반 계정 만듦 */
    CREATE,
    /** 관리자 계정 만듦 */
    CREATE_ADMIN,
    /** 비활성화 (로그인 못 하게) */
    DISABLE,
    /** 다시 활성화 */
    ENABLE,
    /** 비밀번호 초기화 */
    RESET_PASSWORD,
    /** 관리자로 정함 */
    GRANT_ADMIN,
    /** 관리자에서 뺌 */
    REVOKE_ADMIN
}
