package com.ftpupdater.admin;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

/**
 * 테스트용 토큰. api 서버의 JwtTokenIssuer 와 같은 모양으로, 아이디 admin 의 것을 만듭니다.
 */
final class TestTokens {

    private TestTokens() {
    }

    static String bearer(String base64Secret, List<String> roles) {
        SecretKeySpec key = new SecretKeySpec(Base64.getDecoder().decode(base64Secret), "HmacSHA256");
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("ftpupdater-api")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .subject("admin")
                .claim("name", "관리자")
                .claim("roles", roles)
                .claim("ver", 0)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
