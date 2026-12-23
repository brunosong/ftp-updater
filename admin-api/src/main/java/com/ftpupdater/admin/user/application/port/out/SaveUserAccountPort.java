package com.ftpupdater.admin.user.application.port.out;

import java.time.Instant;

/**
 * [출력 포트] 사용자 계정 바꾸기. 계정 전체를 저장하지 않고 필요한 칸만 바꿉니다.
 * (그 사이 api 서버가 바꾼 마지막 로그인 시각 같은 값을 예전 값으로 되돌리지 않게)
 */
public interface SaveUserAccountPort {

    /** 계정을 넣습니다. 같은 아이디가 이미 있으면 아무것도 하지 않고 false */
    boolean insertIfAbsent(String username, String passwordHash, String displayName, boolean admin, Instant createdAt);

    /** 활성/비활성을 바꾸고 로그인 번호를 올립니다. (받은 토큰을 막음) 이미 그 상태이면 false */
    boolean changeEnabled(long userId, boolean enabled);

    /** 관리자 표시를 바꾸고 로그인 번호를 올립니다. (토큰에 든 예전 역할을 막음) 이미 그 상태이면 false */
    boolean changeAdmin(long userId, boolean admin);

    /** 비밀번호를 바꾸고 로그인 번호를 올립니다. (받은 토큰을 막음) */
    void changePassword(long userId, String passwordHash);
}
