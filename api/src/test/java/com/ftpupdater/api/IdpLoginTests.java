package com.ftpupdater.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * IdP(로그인 서버)로 로그인하기. 가짜 IdP(TestIdp)를 띄우고 확인합니다. (docs/로그인 방식.md)
 *   - 기록의 "누가"가 될 사람을 틀리지 않게 찾는지
 *   - 위조되거나 다른 곳에 쓰려던 신분증을 거절하는지
 */
@SpringBootTest
@ActiveProfiles("test")
class IdpLoginTests {

    private static final TestIdp idp = new TestIdp();

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    private MockMvc mvc;

    @DynamicPropertySource
    static void idpSettings(DynamicPropertyRegistry registry) {
        registry.add("app.idp.issuer", idp::address);
        registry.add("app.idp.client-id", () -> TestIdp.CLIENT_ID);
        registry.add("app.idp.client-secret", () -> "test-secret");
        registry.add("app.init-admin.idp-subject", () -> "sub-boss");
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        idp.reset();
        idp.loginAs("sub-kim", "김철수", "kim@example.com");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM app_user WHERE idp_subject IS NOT NULL");
    }

    @Test
    void 처음_온_사람은_권한_없이_등록되고_받은_토큰은_그_사람의_것이다() throws Exception {
        String token = tokenOf(logIn("good-code").andExpect(status().isOk()));

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("kim@example.com"))
                .andExpect(jsonPath("$.displayName").value("김철수"))
                .andExpect(jsonPath("$.admin").value(false));
        mvc.perform(get("/api/upload-modes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void 이름과_이메일이_바뀌어도_같은_사람이고_아이디는_그대로다() throws Exception {
        logIn("good-code").andExpect(status().isOk());
        idp.loginAs("sub-kim", "김영희", "new-kim@example.com");

        logIn("good-code").andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("kim@example.com"))
                .andExpect(jsonPath("$.displayName").value("김영희"));
        assertThat(countIdpUsers()).isEqualTo(1);
    }

    @Test
    void 같은_이메일을_물려받은_다른_사람은_앞사람_계정으로_들어갈_수_없다() throws Exception {
        logIn("good-code").andExpect(status().isOk());
        idp.loginAs("sub-other", "박새로", "kim@example.com");

        logIn("good-code").andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("LOGIN_REJECTED"));
        assertThat(countIdpUsers()).isEqualTo(1);
    }

    @Test
    void 비활성_계정은_IdP_가_확인해_줘도_거절한다() throws Exception {
        logIn("good-code").andExpect(status().isOk());
        jdbc.update("UPDATE app_user SET enabled = false WHERE idp_subject = 'sub-kim'");

        logIn("good-code").andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("LOGIN_REJECTED"));
    }

    @Test
    void 맞지_않는_신분증은_모두_거절하고_등록하지_않는다() throws Exception {
        idp.signedByOther = true;
        expectLoginFailed("위조한 서명");

        idp.reset();
        idp.issuer = "http://other-idp.example.com";
        expectLoginFailed("다른 IdP 의 신분증");

        idp.reset();
        idp.audience = "other-app";
        expectLoginFailed("다른 프로그램에 준 신분증");

        idp.reset();
        idp.nonce = "nonce-of-other-login";
        expectLoginFailed("다른 로그인의 신분증");

        idp.reset();
        idp.expiresAt = Instant.now().minusSeconds(600);
        expectLoginFailed("만료된 신분증");

        idp.reset();
        logIn("used-code").andExpect(status().isUnauthorized());
        assertThat(countIdpUsers()).isZero();
    }

    /** 비밀번호가 없는 계정은 예전 로그인이 가짜 해시와 견주는데, 그 가짜 비밀번호로 들어올 수 있으면 안 됩니다. */
    @Test
    void IdP_사용자는_예전_아이디_비밀번호_로그인으로_들어올_수_없다() throws Exception {
        logIn("good-code").andExpect(status().isOk());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"kim@example.com\",\"password\":\"dummy-password-for-timing\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 설정에_적은_사람만_처음부터_관리자다() throws Exception {
        idp.loginAs("sub-boss", "이관리", "boss@example.com");

        logIn("good-code").andExpect(status().isOk()).andExpect(jsonPath("$.admin").value(true));
    }

    private ResultActions logIn(String code) throws Exception {
        return mvc.perform(post("/api/auth/idp-login").contentType(MediaType.APPLICATION_JSON).content("""
                {"code":"%s","codeVerifier":"verifier-1","nonce":"%s","redirectUri":"http://127.0.0.1:18471/callback"}
                """.formatted(code, TestIdp.NONCE)));
    }

    private void expectLoginFailed(String reason) throws Exception {
        int status = logIn("good-code").andReturn().getResponse().getStatus();
        assertThat(status).as(reason).isEqualTo(401);
    }

    private static String tokenOf(ResultActions login) throws Exception {
        return JsonPath.read(login.andReturn().getResponse().getContentAsString(), "$.accessToken");
    }

    private int countIdpUsers() {
        return jdbc.queryForObject("SELECT count(*) FROM app_user WHERE idp_subject IS NOT NULL", Integer.class);
    }
}
