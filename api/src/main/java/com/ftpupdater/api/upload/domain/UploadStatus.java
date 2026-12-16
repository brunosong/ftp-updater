package com.ftpupdater.api.upload.domain;

/**
 * [도메인] 업로드 진행 상태.
 */
public enum UploadStatus {

    /** 진행 중 (시작했지만 아직 끝나지 않음). 업로드면 "업로드 중", 삭제면 "삭제 중" */
    UPLOADING,

    /** 성공 */
    COMPLETED,

    /** 실패 */
    FAILED
}
