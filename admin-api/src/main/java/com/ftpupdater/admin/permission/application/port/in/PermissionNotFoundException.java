package com.ftpupdater.admin.permission.application.port.in;

/** 그룹이나 사람이 없음 → 404 */
public class PermissionNotFoundException extends RuntimeException {

    public PermissionNotFoundException(String message) {
        super(message);
    }
}
