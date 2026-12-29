package com.ftpupdater.admin.event.domain;

/** 못 보낸 이벤트를 화면에서 나눠 보는 두 가지 */
public enum UnsentKind {
    /** 기다리는 중 (보내는 중인 것도 함께 보임) */
    WAITING,
    /** 하루 동안 실패해서 멈춤 */
    STOPPED
}
