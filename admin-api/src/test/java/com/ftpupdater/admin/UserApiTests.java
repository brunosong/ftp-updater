package com.ftpupdater.admin;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 관리자 서버를 띄워서, 관리자만 들어올 수 있는지와 사용자 목록을 확인합니다.
 * 토큰은 api 서버의 JwtTokenIssuer 와 같은 모양으로 만듭니다.
 */
@SpringBootTest
@ActiveProfiles("test")
class UserApiTests {

    private static final String OTHER_SECRET = "b3RoZXItc2VjcmV0LWtleS1mb3ItdW5pdC10ZXN0cy0xMjM0NTY3ODkwMTIzNA==";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Value("${app.jwt.secret}")
    private String secret;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        jdbc.update("DELETE FROM app_user");
        addUser("kim");
        addUser("lee");
        addUser("park");
    }

    @Test
    void 토큰이_없으면_401() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void 관리자가_아니면_403() throws Exception {
        mvc.perform(get("/api/admin/users").header("Authorization", bearer(secret, List.of())))
                .andExpect(status().isForbidden());
    }

    @Test
    void 다른_비밀키로_만든_관리자_토큰은_401() throws Exception {
        mvc.perform(get("/api/admin/users").header("Authorization", bearer(OTHER_SECRET, List.of("ADMIN"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 관리자는_사용자_목록을_나눠서_본다() throws Exception {
        String token = bearer(secret, List.of("ADMIN"));

        mvc.perform(get("/api/admin/users").param("size", "2").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].username").value("kim"))
                .andExpect(jsonPath("$[1].username").value("lee"));

        mvc.perform(get("/api/admin/users").param("size", "2").param("afterUsername", "lee")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("park"));
    }

    private void addUser(String username) {
        jdbc.update("INSERT INTO app_user (username, password_hash, display_name, enabled, admin, created_at) "
                + "VALUES (?, 'hash', ?, true, false, now())", username, username);
    }

    private static String bearer(String base64Secret, List<String> roles) {
        SecretKeySpec key = new SecretKeySpec(Base64.getDecoder().decode(base64Secret), "HmacSHA256");
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("ftpupdater-api")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .subject("admin")
                .claim("name", "관리자")
                .claim("roles", roles)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
