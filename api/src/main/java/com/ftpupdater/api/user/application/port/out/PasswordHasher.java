package com.ftpupdater.api.user.application.port.out;

/**
 * [출력 포트] 비밀번호 암호화/비교.
 * 어떤 방식(BCrypt 등)을 쓰는지는 adapter/out/security 가 정합니다.
 */
public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String hash);
}
