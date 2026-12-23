package com.ftpupdater.admin;

import com.ftpupdater.admin.permission.domain.PermissionChangeAction;
import com.jayway.jsonpath.JsonPath;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 그룹과 폴더 권한 정하기: 관리자만 할 수 있는지, 바꾼 것이 빠짐없이 기록되는지 확인합니다.
 * (정한 권한으로 파일 요청이 정말 막히는지는 api 의 FileApiTests)
 */
@SpringBootTest
@ActiveProfiles("test")
class PermissionApiTests {

    private static final String GROUPS = "/api/admin/permission-groups";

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
        jdbc.update("DELETE FROM permission_change_record");
        jdbc.update("DELETE FROM user_group_member");
        jdbc.update("DELETE FROM user_group");
        jdbc.update("DELETE FROM app_user");
        jdbc.update("INSERT INTO app_user (username, password_hash, display_name, enabled, admin, created_at) "
                + "VALUES ('admin', 'hash', '관리자', true, true, now()), ('kim', 'hash', '김', true, false, now())");
    }

    @Test
    void 관리자가_아니면_권한을_보지도_바꾸지도_못한다() throws Exception {
        jdbc.update("UPDATE app_user SET admin = false WHERE username = 'admin'");
        String userToken = TestTokens.bearer(secret, List.of()); // 일반 사용자가 정상으로 받은 토큰

        mvc.perform(get(GROUPS).header("Authorization", userToken)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/permission-changes").header("Authorization", userToken)).andExpect(status().isForbidden());
        mvc.perform(post(GROUPS).header("Authorization", userToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"몰래\"}")).andExpect(status().isForbidden());
        mvc.perform(get(GROUPS)).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_group", Long.class)).isZero();
    }

    @Test
    void 그룹_이름을_바꾸면_사람은_그대로이고_앞뒤_이름이_기록된다() throws Exception {
        call(GROUPS, "{\"name\":\"모든 폴더\"}").andExpect(status().isCreated());
        String group = GROUPS + "/" + jdbc.queryForObject("SELECT id FROM user_group", Long.class);
        call(GROUPS, "{\"name\":\"영상팀\"}").andExpect(status().isCreated());
        call(group + "/members", "{\"username\":\"kim\"}").andExpect(status().isNoContent());

        call(group + "/rename", "{\"name\":\"영상팀\"}").andExpect(status().isConflict()); // 다른 그룹이 쓰는 이름 → 기록 없음
        call(group + "/rename", "{\"name\":\"전체\"}").andExpect(status().isOk()).andExpect(jsonPath("$.name").value("전체"));
        call(group + "/rename", "{\"name\":\"전체\"}").andExpect(status().isOk()); // 그대로 → 기록 없음

        mvc.perform(get(GROUPS + "/of-user").header("Authorization", adminToken()).param("username", "kim"))
                .andExpect(jsonPath("$[0].name").value("전체"));
        assertThat(jdbc.queryForList("SELECT group_name || ' > ' || new_group_name FROM permission_change_record "
                + "WHERE action = 'RENAME_GROUP'", String.class)).containsExactly("모든 폴더 > 전체");
        assertThat(actionsOf("GROUP")).containsExactly("RENAME_GROUP", "ADD_MEMBER", "CREATE_GROUP", "CREATE_GROUP");
    }

    @Test
    void 정한_대로_저장되고_정말_바뀐_것만_기록된다() throws Exception {
        call(GROUPS, "{\"name\":\"디자인팀\"}").andExpect(status().isCreated());
        call(GROUPS, "{\"name\":\"디자인팀\"}").andExpect(status().isConflict());
        String group = GROUPS + "/" + jdbc.queryForObject("SELECT id FROM user_group", Long.class);

        String bothModes = "{\"allowNormal\":true,\"allowTranscoding\":true}"; // 새 그룹은 일반만 됨
        call(group + "/upload-modes", bothModes).andExpect(status().isOk()).andExpect(jsonPath("$.allowTranscoding").value(true));
        call(group + "/upload-modes", bothModes).andExpect(status().isOk()); // 그대로 → 기록 없음

        call(group + "/members", "{\"username\":\"kim\"}").andExpect(status().isNoContent());
        call(group + "/members", "{\"username\":\"kim\"}").andExpect(status().isNoContent()); // 이미 있음 → 기록 없음
        call(group + "/members", "{\"username\":\"nobody\"}").andExpect(status().isNotFound());
        call(GROUPS, "{\"name\":\"kim 이 없는 그룹\"}").andExpect(status().isCreated());
        mvc.perform(get(GROUPS + "/of-user").header("Authorization", adminToken()).param("username", "kim"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("디자인팀"));

        call(group + "/folders", folder("/images", true, false)).andExpect(status().isNoContent());
        call(group + "/folders", folder("/images", true, false)).andExpect(status().isNoContent()); // 그대로 → 기록 없음
        call(group + "/folders", folder("/images", true, true)).andExpect(status().isNoContent());
        call(group + "/folders", folder("/images/../secret", true, true)).andExpect(status().isBadRequest());
        mvc.perform(get(group + "/folders").header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].folderPath").value("/images"))
                .andExpect(jsonPath("$[0].canChange").value(true))
                .andExpect(jsonPath("$[0].folderExists").value(false));

        call(group + "/delete", "{}").andExpect(status().isConflict()); // 사람이 남아 있음
        call(group + "/folders/remove", folder("/images", false, false)).andExpect(status().isNoContent());
        call(group + "/members/remove", "{\"username\":\"kim\"}").andExpect(status().isNoContent());
        call(group + "/delete", "{}").andExpect(status().isNoContent());

        // 그룹을 지운 뒤에도 기록은 남음
        List<String> changes = jdbc.queryForList("SELECT concat_ws(' ', changed_by_username, action, target_username, folder_path) "
                + "FROM permission_change_record WHERE group_name = '디자인팀' ORDER BY id", String.class);
        assertThat(changes).containsExactly("admin CREATE_GROUP", "admin CHANGE_UPLOAD_MODE", "admin ADD_MEMBER kim", "admin ALLOW_FOLDER /images",
                "admin CHANGE_FOLDER /images", "admin DISALLOW_FOLDER /images", "admin REMOVE_MEMBER kim", "admin DELETE_GROUP");
        mvc.perform(get("/api/admin/permission-changes").header("Authorization", adminToken()).param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].action").value("DELETE_GROUP"));

        // 화면마다 자기 종류만 보여줌. 둘을 합치면 빠진 기록이 없어야 함
        assertThat(actionsOf("GROUP")).containsExactly("DELETE_GROUP", "REMOVE_MEMBER", "CREATE_GROUP", "ADD_MEMBER", "CREATE_GROUP");
        assertThat(actionsOf("FOLDER")).containsExactly("DISALLOW_FOLDER", "CHANGE_FOLDER", "ALLOW_FOLDER", "CHANGE_UPLOAD_MODE");
        assertThat(PermissionChangeAction.values()).hasSize(9); // 작업을 더했으면 위의 둘 중 하나에도 더할 것
    }

    /** 한 종류의 변경 기록에서 한 일만 (최근 것부터) */
    private List<String> actionsOf(String kind) throws Exception {
        String body = mvc.perform(get("/api/admin/permission-changes").header("Authorization", adminToken()).param("kind", kind))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$[*].action");
    }

    private ResultActions call(String path, String body) throws Exception {
        return mvc.perform(post(path).header("Authorization", adminToken())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String folder(String path, boolean canUpload, boolean canChange) {
        return "{\"folderPath\":\"" + path + "\",\"canUpload\":" + canUpload + ",\"canChange\":" + canChange + "}";
    }

    private String adminToken() {
        return TestTokens.bearer(secret, List.of("ADMIN"));
    }
}
