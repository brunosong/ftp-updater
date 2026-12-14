package com.ftpupdater.api.auth;

import com.ftpupdater.api.auth.dto.LoginRequest;
import com.ftpupdater.api.auth.dto.LoginResponse;
import com.ftpupdater.api.user.AppUser;
import com.ftpupdater.api.user.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 로그인 처리: 아이디/비밀번호 확인 → 토큰 발급.
 */
@Service
public class AuthService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokenService;

    // 없는 아이디로 로그인할 때도 비밀번호 비교 시간을 비슷하게 맞추기 위한 가짜 해시.
    // (응답 속도 차이로 "이 아이디가 존재하는지" 알아내는 것을 막습니다)
    private final String dummyHash;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtTokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        AppUser user = users.findByUsername(request.username()).orElse(null);

        String hash = (user != null) ? user.getPasswordHash() : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);

        // 아이디가 없든, 비밀번호가 틀렸든, 비활성 계정이든 똑같은 메시지를 줍니다.
        if (user == null || !passwordMatches || !user.isEnabled()) {
            throw new LoginFailedException();
        }

        user.recordLogin();
        JwtTokenService.IssuedToken token = tokenService.issue(user);
        return new LoginResponse(token.value(), "Bearer", token.expiresAt(),
                user.getUsername(), user.getDisplayName());
    }
}
