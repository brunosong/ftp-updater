package com.ftpupdater.admin.permission.domain;

/** 권한을 어떻게 바꿨는지 */
public enum PermissionChangeAction {
    CREATE_GROUP,
    RENAME_GROUP,
    DELETE_GROUP,
    /** 올릴 때 쓸 수 있는 접속(일반/트랜스코딩)을 바꿈 */
    CHANGE_UPLOAD_MODE,
    /** 그룹에 사람을 넣음 */
    ADD_MEMBER,
    /** 그룹에서 사람을 뺌 */
    REMOVE_MEMBER,
    /** 폴더를 허용함 */
    ALLOW_FOLDER,
    /** 허용한 폴더에서 할 수 있는 일을 바꿈 */
    CHANGE_FOLDER,
    /** 허용한 폴더를 뺌 */
    DISALLOW_FOLDER
}
