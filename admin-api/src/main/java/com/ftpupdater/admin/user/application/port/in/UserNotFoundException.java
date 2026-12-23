package com.ftpupdater.admin.user.application.port.in;

/** 없는 사용자 번호 */
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(long userId) {
        super("사용자를 찾을 수 없습니다. (번호 " + userId + ")");
    }
}
