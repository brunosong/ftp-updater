package com.ftpupdater.admin.user.application.port.out;

/**
 * [출력 포트] 비밀번호 암호화. 로그인할 때 비교하는 일은 api 서버가 합니다. (두 서버의 방식이 같아야 함)
 */
public interface PasswordHasher {

    String hash(String rawPassword);
}
