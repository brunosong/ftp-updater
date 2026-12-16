package com.ftpupdater.api.upload.domain;

/**
 * [도메인] 기록한 작업이 무엇이었는지.
 * 같은 폴더에 같은 이름의 파일이 이미 올라가 있었으면 "덮어씀"입니다.
 * 파일을 지운 것도 같은 기록 표에 "삭제"로 남깁니다. (누가 · 언제 지웠는지 알 수 있게)
 */
public enum UploadAction {

    /** 새로 올림 */
    NEW,

    /** 같은 이름의 파일을 덮어씀 */
    OVERWRITE,

    /** 저장소에서 파일을 지움 */
    DELETE
}
