package com.ftpupdater.api.upload.domain;

/**
 * [도메인] 기록에 남기는 작업 종류.
 */
public enum FileAction {

    /** 새로 올림 */
    NEW,

    /** 같은 폴더에 같은 이름의 파일이 있어서 덮어씀 */
    OVERWRITE,

    /** 내려받음 */
    DOWNLOAD,

    /** 지움 */
    DELETE,

    /** 다른 폴더로 옮김 (원래 폴더는 기록의 fromFolderPath) */
    MOVE
}
