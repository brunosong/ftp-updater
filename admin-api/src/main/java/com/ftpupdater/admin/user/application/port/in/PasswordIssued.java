package com.ftpupdater.admin.user.application.port.in;

import com.ftpupdater.admin.user.domain.UserAccount;

/**
 * 새로 만든 임시 비밀번호. DB 에는 해시만 남아서, 이 응답을 놓치면 다시 볼 수 없습니다. (초기화를 다시 해야 함)
 */
public record PasswordIssued(UserAccount user, String temporaryPassword) {

    /** 로그에 비밀번호가 찍히지 않게 */
    @Override
    public String toString() {
        return "PasswordIssued[user=" + user.username() + "]";
    }
}
