package com.ftpupdater.admin.user.adapter.in.web;

import com.ftpupdater.admin.user.application.port.in.PasswordIssued;

/**
 * 계정 추가·비밀번호 초기화 응답. 임시 비밀번호는 이 응답에서 한 번만 볼 수 있습니다.
 */
record PasswordIssuedResponse(UserResponse user, String temporaryPassword) {

    static PasswordIssuedResponse from(PasswordIssued issued) {
        return new PasswordIssuedResponse(UserResponse.from(issued.user()), issued.temporaryPassword());
    }

    /** 로그에 비밀번호가 찍히지 않게 */
    @Override
    public String toString() {
        return "PasswordIssuedResponse[user=" + user.username() + "]";
    }
}
