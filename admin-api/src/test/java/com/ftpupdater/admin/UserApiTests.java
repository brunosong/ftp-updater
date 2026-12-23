package com.ftpupdater.admin;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 관리자 서버를 띄워서, 관리자만 들어올 수 있는지와 사용자 관리(변경 기록 포함)를 확인합니다.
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
        jdbc.update("DELETE FROM user_change_record");
        jdbc.update("DELETE FROM app_user");
        addUser("admin");
        jdbc.update("UPDATE app_user SET admin = true WHERE username = 'admin'");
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
        jdbc.update("UPDATE app_user SET admin = false WHERE username = 'admin'"); // 일반 사용자가 정상으로 받은 토큰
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

        mvc.perform(get("/api/admin/users").param("size", "2").param("fromUsername", "kim")
                        .header("Authorization", token))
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

    @Test
    void 계정을_만들면_임시_비밀번호를_주고_기록을_남긴다() throws Exception {
        String response = mvc.perform(post("/api/admin/users").header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"choi\",\"displayName\":\"최하나\",\"admin\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.username").value("choi"))
                .andReturn().getResponse().getContentAsString();
        String temporaryPassword = response.replaceAll(".*\"temporaryPassword\":\"([^\"]+)\".*", "$1");

        // DB 에는 해시만 있고, 그 해시는 준 비밀번호와 맞음 (api 서버의 로그인이 이렇게 비교함)
        String hash = jdbc.queryForObject("SELECT password_hash FROM app_user WHERE username = 'choi'", String.class);
        assertThat(new BCryptPasswordEncoder().matches(temporaryPassword, hash)).isTrue();
        assertThat(changesOf("choi")).containsExactly("admin CREATE");
    }

    @Test
    void 이미_있는_아이디로는_만들지_못하고_원래_계정은_그대로다() throws Exception {
        mvc.perform(post("/api/admin/users").header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"kim\",\"displayName\":\"다른 사람\",\"admin\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_TAKEN"));

        assertThat(jdbc.queryForObject("SELECT display_name FROM app_user WHERE username = 'kim'", String.class)).isEqualTo("kim");
        assertThat(changesOf("kim")).isEmpty();
    }

    @Test
    void 비활성화와_비밀번호_초기화는_받은_토큰을_막고_기록을_남긴다() throws Exception {
        mvc.perform(post("/api/admin/users/{id}/disable", idOf("kim")).header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
        // 두 번 눌러도 바뀐 것이 없으니 기록은 한 줄
        mvc.perform(post("/api/admin/users/{id}/disable", idOf("kim")).header("Authorization", adminToken()))
                .andExpect(status().isOk());
        assertThat(loginVersionOf("kim")).isEqualTo(1);

        mvc.perform(post("/api/admin/users/{id}/enable", idOf("kim")).header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true));
        mvc.perform(post("/api/admin/users/{id}/reset-password", idOf("kim")).header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.temporaryPassword").isNotEmpty());

        assertThat(loginVersionOf("kim")).isEqualTo(3); // 번호가 바뀌면 예전 토큰은 못 씀
        assertThat(changesOf("kim")).containsExactly("admin DISABLE", "admin ENABLE", "admin RESET_PASSWORD");
        mvc.perform(get("/api/admin/users/{id}/changes", idOf("kim")).header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].action").value("RESET_PASSWORD"));
    }

    @Test
    void 자기_계정은_비활성화하지_못한다() throws Exception {
        mvc.perform(post("/api/admin/users/{id}/disable", idOf("admin")).header("Authorization", adminToken()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CANNOT_DISABLE_SELF"));
    }

    @Test
    void 비활성화된_관리자의_토큰은_401() throws Exception {
        jdbc.update("UPDATE app_user SET enabled = false WHERE username = 'admin'");
        mvc.perform(get("/api/admin/users").header("Authorization", adminToken())).andExpect(status().isUnauthorized());
    }

    private String adminToken() {
        return bearer(secret, List.of("ADMIN"));
    }

    private long idOf(String username) {
        return jdbc.queryForObject("SELECT id FROM app_user WHERE username = ?", Long.class, username);
    }

    private int loginVersionOf(String username) {
        return jdbc.queryForObject("SELECT login_version FROM app_user WHERE username = ?", Integer.class, username);
    }

    /** "누가 무엇을" 을 남긴 순서대로 */
    private List<String> changesOf(String username) {
        return jdbc.queryForList("SELECT changed_by_username || ' ' || action FROM user_change_record "
                + "WHERE target_username = ? ORDER BY id", String.class, username);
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
                .claim("ver", 0)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
