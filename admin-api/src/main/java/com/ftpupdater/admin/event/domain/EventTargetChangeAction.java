package com.ftpupdater.admin.event.domain;

/** 보낼 곳에 한 일 */
public enum EventTargetChangeAction {
    CREATE,
    UPDATE,
    ENABLE,
    DISABLE,
    /** 못 보낸 이벤트를 다시 보내게 함 */
    RESEND,
    /** 못 보낸 이벤트를 버림 */
    DISCARD,
    /** 시험 보내기. api 서버가 보내고 기록합니다. */
    TEST
}
