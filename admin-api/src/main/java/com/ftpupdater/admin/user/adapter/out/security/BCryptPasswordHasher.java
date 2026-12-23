package com.ftpupdater.admin.user.adapter.out.security;

import com.ftpupdater.admin.user.application.port.out.PasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * [출력 어댑터] 비밀번호를 BCrypt 방식으로 암호화합니다. api 서버의 BCryptPasswordHasher 와 같은 방식이어야 합니다.
 */
@Component
class BCryptPasswordHasher implements PasswordHasher {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }
}
