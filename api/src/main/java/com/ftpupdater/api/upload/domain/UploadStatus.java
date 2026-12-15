package com.ftpupdater.api.upload.domain;

/**
 * [도메인] 업로드 진행 상태.
 */
public enum UploadStatus {

    /** 업로드 중 (시작했지만 아직 끝나지 않음) */
    UPLOADING,

    /** 업로드 성공 */
    COMPLETED,

    /** 업로드 실패 */
    FAILED
}
