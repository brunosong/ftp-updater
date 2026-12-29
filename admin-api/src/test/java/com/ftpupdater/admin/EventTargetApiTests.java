package com.ftpupdater.admin;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 이벤트를 보낼 곳 정하기: 관리자만 되는지, 인증 키가 새지 않는지, 바꾼 것이 기록되는지,
 * 이벤트를 다시 보내고 버릴 때 다른 이벤트를 건드리지 않는지 확인합니다. (실제로 보내는 것은 api 의 EventSendTests)
 */
@SpringBootTest(properties = "app.event.secret-key=" + EventTargetApiTests.SECRET_KEY)
@ActiveProfiles("test")
class EventTargetApiTests {

    /** 테스트용 가짜 키 (32바이트) */
    static final String SECRET_KEY = "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=";

    private static final String TARGETS = "/api/admin/event-targets";
    private static final String JSON_BODY = "{\\\"name\\\":\\\"{{파일이름}}\\\",\\\"size\\\":{{크기}}}";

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
        cleanUp();
        jdbc.update("DELETE FROM app_user");
        jdbc.update("INSERT INTO app_user (username, password_hash, display_name, enabled, admin, created_at) "
                + "VALUES ('admin', 'hash', '관리자', true, true, now())");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM event_target_change_record");
        jdbc.update("DELETE FROM event_waiting");
        jdbc.update("DELETE FROM event_target_header");
        jdbc.update("DELETE FROM event_target");
    }

    @Test
    void 관리자가_아니면_보지도_만들지도_못한다() throws Exception {
        jdbc.update("UPDATE app_user SET admin = false WHERE username = 'admin'");
        String userToken = TestTokens.bearer(secret, List.of());

        mvc.perform(get(TARGETS).header("Authorization", userToken)).andExpect(status().isForbidden());
        mvc.perform(post(TARGETS).header("Authorization", userToken).contentType(MediaType.APPLICATION_JSON)
                .content(settings("몰래", JSON_BODY, ""))).andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM event_target", Long.class)).isZero();
    }

    @Test
    void 인증_키는_암호화해_저장하고_화면과_기록에_다시_나오지_않는다() throws Exception {
        String created = call(TARGETS, settings("CMS", JSON_BODY, header("Authorization", "\"Bearer my-key-1\"", true)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.enabled").value(false))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String target = TARGETS + "/" + JsonPath.read(created, "$.id");
        String saved = savedHeaderValue();
        assertThat(decrypt(saved)).isEqualTo("Bearer my-key-1");

        // 값을 비우고 다른 것만 바꾸면 저장된 키는 그대로
        String renamed = call(target + "/update", update(settings("CMS2", JSON_BODY, header("Authorization", "null", true)), created))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(savedHeaderValue()).isEqualTo(saved);

        // 비밀 표시를 풀어서 저장된 키를 보려는 것은 거절
        call(target + "/update", update(settings("CMS2", JSON_BODY, header("Authorization", "null", false)), renamed))
                .andExpect(status().isBadRequest());

        call(target + "/update", update(settings("CMS2", JSON_BODY, header("Authorization", "\"Bearer my-key-2\"", true)), renamed))
                .andExpect(status().isOk());
        assertThat(decrypt(savedHeaderValue())).isEqualTo("Bearer my-key-2");

        String changes = read("/api/admin/event-target-changes");
        assertThat(created + renamed + read(target) + read(TARGETS) + changes).doesNotContain("my-key").doesNotContain(saved);
        assertThat(changes).contains("이름: CMS → CMS2").contains("헤더 Authorization 바꿈");
        assertThat(actions()).containsExactly("CREATE", "UPDATE", "UPDATE");
    }

    @Test
    void 정말_바뀐_것만_기록되고_다른_관리자가_먼저_고쳤으면_거절한다() throws Exception {
        String created = create("CMS");
        String target = TARGETS + "/" + JsonPath.read(created, "$.id");

        call(target + "/update", update(settings("CMS", JSON_BODY, ""), created)).andExpect(status().isOk()); // 그대로 → 기록 없음
        call(target + "/enable", "{}").andExpect(jsonPath("$.enabled").value(true));
        call(target + "/enable", "{}").andExpect(status().isOk()); // 그대로 → 기록 없음
        call(target + "/update", update(settings("늦은 수정", JSON_BODY, ""), created)).andExpect(status().isConflict()); // 켜기 전 화면
        call(TARGETS, settings("CMS", JSON_BODY, "")).andExpect(status().isConflict()); // 같은 이름

        assertThat(actions()).containsExactly("CREATE", "ENABLE");
    }

    /** 이런 설정이 저장되면 이벤트가 하나도 나가지 못하고 쌓이기만 합니다. */
    @Test
    void 보낼_수_없는_설정은_저장하지_않는다() throws Exception {
        call(TARGETS, settings("모르는 빈칸", "{\\\"name\\\":\\\"{{파일명}}\\\"}", "")).andExpect(status().isBadRequest());
        call(TARGETS, settings("깨진 JSON", "{\\\"name\\\":{{파일이름}}}", "")).andExpect(status().isBadRequest());
        call(TARGETS, settings("주소", JSON_BODY, "").replace("https://", "ftp://")).andExpect(status().isBadRequest());
        call(TARGETS, settings("못 쓰는 헤더", JSON_BODY, header("Host", "\"a\"", false))).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM event_target", Long.class)).isZero();
    }

    @Test
    void 다시_보내기와_버리기는_고른_것만_바꾸고_보내는_중인_것은_건드리지_않는다() throws Exception {
        int cms = JsonPath.read(create("CMS"), "$.id");
        int other = JsonPath.read(create("다른 곳"), "$.id");
        long stopped = addEvent(cms, "STOPPED", "a.mp4");
        long sending = addEvent(cms, "SENDING", "b.mp4");
        long waiting = addEvent(cms, "WAITING", "c.mp4");
        long others = addEvent(other, "STOPPED", "d.mp4");
        String events = TARGETS + "/" + cms + "/unsent";
        String all = "{\"eventIds\":[" + stopped + "," + sending + "," + waiting + "," + others + "]}";

        call(events + "/resend", all).andExpect(status().isOk()).andExpect(jsonPath("$.count").value(2));
        assertThat(stateOf(stopped)).isEqualTo("WAITING 0 지금"); // 하루를 처음부터 다시 셈
        assertThat(stateOf(waiting)).isEqualTo("WAITING 3 지금");
        assertThat(stateOf(sending)).isEqualTo("SENDING 3 나중");
        assertThat(stateOf(others)).isEqualTo("STOPPED 3 나중");

        call(events + "/discard-all", "{\"kind\":\"WAITING\"}").andExpect(jsonPath("$.count").value(2))
                .andExpect(jsonPath("$.hasMore").value(false));
        call(events + "/discard", all).andExpect(jsonPath("$.count").value(0)); // 바뀐 것이 없으면 기록도 없음
        assertThat(jdbc.queryForList("SELECT id FROM event_waiting ORDER BY id", Long.class)).containsExactly(sending, others);

        assertThat(jdbc.queryForList("SELECT action || ' ' || detail FROM event_target_change_record "
                + "WHERE action <> 'CREATE' ORDER BY id", String.class))
                .hasSize(2)
                .allMatch(text -> text.contains("이벤트 2건: ") && text.contains("/영상/a.mp4") && text.contains("/영상/c.mp4"));
    }

    // ───────── 도우미 ─────────

    private ResultActions call(String url, String body) throws Exception {
        return mvc.perform(post(url).header("Authorization", adminToken()).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String read(String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", adminToken())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String create(String name) throws Exception {
        return call(TARGETS, settings(name, JSON_BODY, "")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String adminToken() {
        return TestTokens.bearer(secret, List.of("ADMIN"));
    }

    private static String settings(String name, String body, String headers) {
        return "{\"name\":\"" + name + "\",\"folderPath\":\"/영상\",\"onNew\":true,\"onOverwrite\":true,\"onMove\":true,\"onDelete\":true,"
                + "\"httpMethod\":\"POST\",\"url\":\"https://cms.example.com/hook?file={{파일이름}}\",\"bodyType\":\"JSON\","
                + "\"bodyTemplate\":\"" + body + "\",\"maxConcurrent\":100,\"headers\":[" + headers + "]}";
    }

    /** @param jsonValue 따옴표까지 든 JSON 값. 저장된 값을 그대로 두려면 null 이라는 글자 */
    private static String header(String name, String jsonValue, boolean secretHeader) {
        return "{\"name\":\"" + name + "\",\"value\":" + jsonValue + ",\"secret\":" + secretHeader + "}";
    }

    private static String update(String settings, String seenTarget) {
        return "{\"settings\":" + settings + ",\"updatedAt\":\"" + JsonPath.read(seenTarget, "$.updatedAt") + "\"}";
    }

    private long addEvent(long targetId, String state, String fileName) {
        return jdbc.queryForObject("INSERT INTO event_waiting (event_id, target_id, record_id, action, folder_path, file_name, file_size,"
                + " username, display_name, recorded_at, status, next_attempt_at, attempt_count, first_attempt_at)"
                + " VALUES (gen_random_uuid()::text, ?, 1, 'NEW', '/영상', ?, 1, 'kim', '김', now(), ?, now() + interval '1 hour', 3, now())"
                + " RETURNING id", Long.class, targetId, fileName, state);
    }

    private String stateOf(long eventId) {
        return jdbc.queryForObject("SELECT status || ' ' || attempt_count || CASE WHEN next_attempt_at <= now() THEN ' 지금' ELSE ' 나중' END"
                + " FROM event_waiting WHERE id = ?", String.class, eventId);
    }

    private String savedHeaderValue() {
        return jdbc.queryForObject("SELECT value FROM event_target_header WHERE name = 'Authorization'", String.class);
    }

    private List<String> actions() {
        return jdbc.queryForList("SELECT action FROM event_target_change_record ORDER BY id", String.class);
    }

    /** api 서버의 HeaderSecretReader 와 같은 방법으로 풉니다. */
    private static String decrypt(String saved) throws Exception {
        byte[] bytes = Base64.getDecoder().decode(saved);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(Base64.getDecoder().decode(SECRET_KEY), "AES"),
                new GCMParameterSpec(128, bytes, 0, 12));
        return new String(cipher.doFinal(bytes, 12, bytes.length - 12), StandardCharsets.UTF_8);
    }
}
