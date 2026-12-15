package com.ftpupdater.api.upload.domain;

/**
 * [도메인] 업로드가 어떤 작업이었는지.
 * 같은 폴더에 같은 이름의 파일이 이미 올라가 있었으면 "덮어씀"입니다.
 */
public enum UploadAction {

    /** 새로 올림 */
    NEW,

    /** 같은 이름의 파일을 덮어씀 */
    OVERWRITE
}
