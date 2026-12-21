package com.ftpupdater.api.upload.domain;

/** [도메인] 저장소 점검 작업의 상태 */
public enum ScanStatus {

    /** 만들어졌고 아직 시작 전 */
    WAITING,

    /** 조금씩 진행 중 */
    RUNNING,

    /** 끝까지 다 봄 */
    DONE,

    /** 같은 곳에서 여러 번 실패해서 멈춤 (lastError 에 이유) */
    FAILED
}
