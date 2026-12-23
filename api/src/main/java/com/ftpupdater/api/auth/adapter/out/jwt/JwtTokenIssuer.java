package com.ftpupdater.api.auth.adapter.out.jwt;

import com.ftpupdater.api.auth.application.port.out.TokenIssuer;
import com.ftpupdater.api.auth.config.JwtProperties;
import com.ftpupdater.api.user.AuthenticatedUser;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * [출력 어댑터] 출력 포트(TokenIssuer)를 JWT로 구현합니다.
 */
@Component
class JwtTokenIssuer implements TokenIssuer {

    private final JwtEncoder encoder;
    private final JwtProperties properties;

    JwtTokenIssuer(JwtEncoder encoder, JwtProperties properties) {
        this.encoder = encoder;
        this.properties = properties;
    }

    /** 토큰에 담는 역할. 관리자면 ["ADMIN"], 아니면 빈 목록. (SecurityConfig 가 이 값으로 관리자 API 를 막음) */
    private static List<String> rolesOf(AuthenticatedUser user) {
        if (user.admin()) {
            return List.of("ADMIN");
        }
        return List.of();
    }

    @Override
    public IssuedToken issue(AuthenticatedUser user) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.expiration());

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(user.username())
                .claim("uid", user.id())
                .claim("name", user.displayName())
                .claim("roles", rolesOf(user))
                .claim("ver", user.loginVersion()) // 로그인 번호. 비활성화·비밀번호 초기화 뒤에는 안 맞아서 거부됨
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }
}
