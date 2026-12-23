package com.ftpupdater.admin.user.application.port.in;

/** 이미 있는 아이디. 비활성 계정의 아이디도 다시 쓸 수 없습니다. (기록의 "누가"가 두 사람이 되므로) */
public class UsernameTakenException extends RuntimeException {

    public UsernameTakenException(String username) {
        super("이미 있는 아이디입니다: " + username);
    }
}
