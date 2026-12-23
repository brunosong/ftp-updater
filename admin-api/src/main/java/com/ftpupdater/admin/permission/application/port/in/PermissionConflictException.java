package com.ftpupdater.admin.permission.application.port.in;

/** 지금 상태로는 할 수 없음 (같은 이름의 그룹, 사람이 남은 그룹 지우기) → 409 */
public class PermissionConflictException extends RuntimeException {

    public PermissionConflictException(String message) {
        super(message);
    }
}
