package com.ftpupdater.api.permission;

/** 폴더에서 하려는 일. 관리자가 폴더를 허용할 때 고르는 것과 같습니다. */
public enum FolderAction {

    /** 보기·내려받기. 폴더가 허용되면 언제나 됨 */
    VIEW("보거나 내려받을"),

    /** 올리기 (덮어쓰기 포함) */
    UPLOAD("올릴"),

    /** 옮기기·삭제 */
    CHANGE("옮기거나 지울");

    private final String text; // 오류 메시지에 씀: "이 폴더에 [올릴] 권한이 없습니다"

    FolderAction(String text) {
        this.text = text;
    }

    public String text() {
        return text;
    }
}
