package com.ftpupdater.api;

import org.springframework.test.web.servlet.ResultActions;
import com.ftpupdater.api.file.application.port.in.FinishPendingMovesUseCase;
import com.ftpupdater.api.file.FileCatalog;
import com.ftpupdater.api.file.StoredFile;
import com.ftpupdater.api.file.application.port.in.FinishPendingDeletesUseCase;
import com.ftpupdater.api.file.application.port.in.FixFileCountsUseCase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 파일 API 전체를 확인합니다: 올리기 → 목록 → 내려받기 → 덮어쓰기 → 삭제 → 기록 검색.
 * 저장소는 가짜 SFTP 서버(TestSftpServer)를 씁니다. 파일이 실제로 SFTP 에 저장되는지까지 봅니다.
 */
@SpringBootTest
@ActiveProfiles("test")
class FileApiTests {

    private static final String BASE_PATH = "/cdn";

    private static TestSftpServer sftpServer;

    @Autowired
    private FinishPendingMovesUseCase finishPendingMovesUseCase;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private FinishPendingDeletesUseCase finishPendingDeletesUseCase;

    @Autowired
    private FixFileCountsUseCase fixFileCountsUseCase;

    @Autowired
    private FileCatalog fileCatalog;

    private MockMvc mvc;
    private String folder; // 테스트마다 다른 폴더 (예: /t-1a2b3c4d), 테스트끼리 섞이지 않게

    @DynamicPropertySource
    static void sftpSettings(DynamicPropertyRegistry registry) throws IOException {
        sftpServer = TestSftpServer.start();
        registry.add("app.sftp.host", () -> "localhost");
        registry.add("app.sftp.port", () -> sftpServer.port());
        registry.add("app.sftp.username", () -> TestSftpServer.USERNAME);
        registry.add("app.sftp.password", () -> TestSftpServer.PASSWORD);
        registry.add("app.sftp.host-key-fingerprint", () -> sftpServer.fingerprint());
        registry.add("app.sftp.base-path", () -> BASE_PATH);
    }

    @AfterAll
    static void stopSftpServer() throws IOException {
        sftpServer.stop();
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        TestPermissions.allowEverything(jdbc, "kim", "lee", "hong", "park", "boss");
        folder = "/t-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // ───────── 도우미 ─────────

    private static RequestPostProcessor loggedInAs(String username) {
        return jwt().jwt(token -> token.subject(username).claim("name", username + "님"));
    }

    /** 관리자로 로그인한 요청 (토큰에 roles: ["ADMIN"] 이 있는 것과 같음) */
    private static RequestPostProcessor loggedInAsAdmin(String username) {
        return jwt().jwt(token -> token.subject(username).claim("name", username + "님"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    /** 기록 검색에 꼭 있어야 하는 기간: 하루 전 ~ 한 시간 뒤 */
    private static RequestPostProcessor recentPeriod() {
        return request -> {
            request.addParameter("from", Instant.now().minusSeconds(24 * 3600).toString());
            request.addParameter("to", Instant.now().plusSeconds(3600).toString());
            return request;
        };
    }

    /** 가짜 SFTP 서버 안에서 이 테스트 폴더의 파일 위치 */
    private Path fileInStorage(String fileName) {
        return sftpServer.root().resolve(BASE_PATH.substring(1) + folder + "/" + fileName);
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    // ───────── 올리기 ─────────

    @Test
    void 올리면_SFTP에_저장되고_목록과_기록에_남는다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folder + "/banner").param("fileName", "main 1.txt")
                        .header("X-Client-Version", "1.2.3")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("배너 내용")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.action").value("NEW"))
                .andExpect(jsonPath("$.username").value("kim"))
                .andExpect(jsonPath("$.displayName").value("kim님"))
                .andExpect(jsonPath("$.fileSize").value(bytes("배너 내용").length))
                .andExpect(jsonPath("$.clientVersion").value("1.2.3"))
                .andExpect(jsonPath("$.recordedAt").isNotEmpty());

        // 실제 SFTP 저장소에 저장됨
        assertThat(sftpServer.root().resolve(BASE_PATH.substring(1) + folder + "/banner/main 1.txt"))
                .hasContent("배너 내용");

        // 폴더 목록: 상위 폴더까지 생김
        mvc.perform(get("/api/folders").with(loggedInAs("hong")).param("parentPath", folder))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].path").value(folder + "/banner"))
                .andExpect(jsonPath("$[0].fileCount").value(1));

        // 파일 목록: 누가 올렸는지 보임
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder + "/banner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fileName").value("main 1.txt"))
                .andExpect(jsonPath("$[0].uploadedBy").value("kim님"));
    }

    @Test
    void 같은_이름으로_다시_올리면_덮어쓰고_OVERWRITE로_기록한다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "a.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("처음")))
                .andExpect(jsonPath("$.action").value("NEW"));

        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("lee"))
                        .param("folderPath", folder).param("fileName", "a.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("바뀐 내용")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("OVERWRITE"));

        assertThat(fileInStorage("a.txt")).hasContent("바뀐 내용");
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].uploadedBy").value("lee님"));
    }

    @Test
    void 경로를_빠져나가는_폴더나_이름은_거부한다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", "/images/../..").param("fileName", "a.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("x")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "..")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("x")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 로그인하지_않으면_올릴_수_없다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL")
                        .param("folderPath", folder).param("fileName", "a.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("x")))
                .andExpect(status().isUnauthorized());

        assertThat(fileInStorage("a.txt")).doesNotExist();
    }

    // ───────── 내려받기 ─────────

    @Test
    void 올린_파일을_같은_내용으로_내려받고_기록에_남는다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "report 1.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("내려받을 내용")))
                .andExpect(status().isOk());

        mvc.perform(get("/api/files/content").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "report 1.txt"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(content().bytes(bytes("내려받을 내용")));

        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod()).param("folderPath", folder))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].action").value("DOWNLOAD"))   // 최근 것부터
                .andExpect(jsonPath("$[0].username").value("hong"))
                .andExpect(jsonPath("$[1].action").value("NEW"));
    }

    @Test
    void 목록에_없는_파일을_내려받으면_404() throws Exception {
        mvc.perform(get("/api/files/content").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "없는파일.txt"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FILE_NOT_FOUND"));
    }

    // ───────── 삭제 ─────────

    @Test
    void 지우면_SFTP와_목록에서_사라지고_누가_지웠는지_기록한다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "old.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("지울 파일")))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/files").with(loggedInAs("park"))
                        .param("folderPath", folder).param("fileName", "old.txt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("DELETE"))
                .andExpect(jsonPath("$.username").value("park"))
                .andExpect(jsonPath("$.fileSize").value(bytes("지울 파일").length));

        assertThat(fileInStorage("old.txt")).doesNotExist();
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$", hasSize(0)));

        // 다시 지우려 하면 404
        mvc.perform(delete("/api/files").with(loggedInAs("park"))
                        .param("folderPath", folder).param("fileName", "old.txt"))
                .andExpect(status().isNotFound());
    }

    @Test
    void 지운_뒤_기록을_못_남기고_끊겨도_나중에_누가_지웠는지_채운다() throws Exception {
        String fileName = "끊김-" + folder.substring(1) + ".txt";
        uploadFile(folder, fileName, "지울 파일");

        // 이 파일의 기록만 저장이 안 되게 막아서 "저장소에서는 지웠는데 기록을 못 남김"을 만듭니다.
        jdbc.execute("ALTER TABLE file_record ADD CONSTRAINT ck_test_block CHECK (file_name <> '" + fileName + "') NOT VALID");
        try {
            Throwable failure = catchThrowable(() -> mvc.perform(delete("/api/files").with(loggedInAs("park"))
                    .param("folderPath", folder).param("fileName", fileName)).andExpect(status().isOk()));
            assertThat(failure).isNotNull();
        } finally {
            jdbc.execute("ALTER TABLE file_record DROP CONSTRAINT ck_test_block");
        }
        assertThat(fileInStorage(fileName)).doesNotExist();
        assertThat(deleteRecordCount(fileName)).isZero();

        // 방금 요청한 것은 아직 지우는 중일 수 있어서 건드리지 않음
        finishPendingDeletesUseCase.finishPending();
        assertThat(deleteRecordCount(fileName)).isZero();

        // 시간이 지난 뒤에는 채움. 여러 번 돌아도 한 줄만
        makePendingDeleteOld(fileName);
        finishPendingDeletesUseCase.finishPending();
        finishPendingDeletesUseCase.finishPending();

        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod())
                        .param("folderPath", folder).param("action", "DELETE"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("park"))
                .andExpect(jsonPath("$[0].fileName").value(fileName));
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$", hasSize(0)));
        assertThat(pendingDeleteCount(fileName)).isZero();
    }

    @Test
    void 지워지지_않은_요청은_기록하지_않고_파일도_그대로_둔다() throws Exception {
        String fileName = "그대로-" + folder.substring(1) + ".txt";
        uploadFile(folder, fileName, "남아 있어야 함");
        jdbc.update("INSERT INTO pending_delete (delete_id, username, display_name, folder_path, file_name, file_size, requested_at)"
                + " VALUES (?, 'park', 'park님', ?, ?, 1, now())", UUID.randomUUID().toString(), folder, fileName);
        makePendingDeleteOld(fileName);

        finishPendingDeletesUseCase.finishPending();

        assertThat(fileInStorage(fileName)).exists();
        assertThat(deleteRecordCount(fileName)).isZero();
        assertThat(pendingDeleteCount(fileName)).isZero();
    }

    private int deleteRecordCount(String fileName) {
        return jdbc.queryForObject("SELECT count(*) FROM file_record WHERE file_name = ? AND action = 'DELETE'",
                Integer.class, fileName);
    }

    private int pendingDeleteCount(String fileName) {
        return jdbc.queryForObject("SELECT count(*) FROM pending_delete WHERE file_name = ?", Integer.class, fileName);
    }

    /** 10분 전에 요청한 것처럼 바꿉니다. (파일도 그보다 먼저 올린 것으로) */
    private void makePendingDeleteOld(String fileName) {
        jdbc.update("UPDATE pending_delete SET requested_at = now() - interval '10 minutes' WHERE file_name = ?", fileName);
        jdbc.update("UPDATE stored_file SET modified_at = now() - interval '20 minutes' WHERE file_name = ?", fileName);
    }

    // ───────── 기록 검색 ─────────

    @Test
    void 기록을_사람과_파일_이름으로_찾을_수_있다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "kim_file.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("1")))
                .andExpect(status().isOk());
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("lee"))
                        .param("folderPath", folder).param("fileName", "lee_file.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("2")))
                .andExpect(status().isOk());

        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod())
                        .param("folderPath", folder).param("username", "lee"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fileName").value("lee_file.txt"));

        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod())
                        .param("folderPath", folder).param("fileName", "KIM_"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("kim"));
    }

    @Test
    void 일반_사용자는_다른_사람_아이디를_보내도_자기_기록만_본다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "kim_file.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("1")))
                .andExpect(status().isOk());
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("lee"))
                        .param("folderPath", folder).param("fileName", "lee_file.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("2")))
                .andExpect(status().isOk());

        // 조건 없이 찾아도 자기 것만
        mvc.perform(get("/api/records").with(loggedInAs("lee")).with(recentPeriod()).param("folderPath", folder))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("lee"));

        // 주소에 다른 사람 아이디를 직접 적어 보내도 자기 것만
        mvc.perform(get("/api/records").with(loggedInAs("lee")).with(recentPeriod())
                        .param("folderPath", folder).param("username", "kim"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("lee"));
    }

    // ───────── 저장소 실패 ─────────

    @Test
    void 저장소에서_파일이_사라졌으면_내려받기는_502이고_기록을_남기지_않는다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "gone.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("곧 사라짐")))
                .andExpect(status().isOk());
        Files.delete(fileInStorage("gone.txt")); // 이 프로그램을 거치지 않고 지워짐 (예: 파일질라)

        mvc.perform(get("/api/files/content").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "gone.txt"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("STORAGE_ERROR"));

        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod()).param("folderPath", folder))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].action").value("NEW"));
    }

    // ───────── 관리자 기록 검색 ─────────

    @Test
    void 관리자는_누가_내려받았는지만_골라_볼_수_있다() throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "secret.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("비밀 문서")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/files/content").with(loggedInAs("lee"))
                        .param("folderPath", folder).param("fileName", "secret.txt"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod())
                        .param("folderPath", folder).param("action", "DOWNLOAD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("lee"))
                .andExpect(jsonPath("$[0].fileName").value("secret.txt"));
    }

    @Test
    void 관리자가_아니면_관리자_기록_검색은_403() throws Exception {
        mvc.perform(get("/api/admin/records").with(loggedInAs("kim")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/records/file").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "a.txt"))
                .andExpect(status().isForbidden());
    }

    @Test
    void 작업_종류가_틀리면_400() throws Exception {
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod()).param("action", "HACK"))
                .andExpect(status().isBadRequest());
    }

    // ───────── 옮기기 ─────────

    /** 테스트 폴더에 파일 하나를 올립니다. */
    private void uploadFile(String folderPath, String fileName, String text) throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("kim"))
                        .param("folderPath", folderPath).param("fileName", fileName)
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes(text)))
                .andExpect(status().isOk());
    }

    private Path pathInStorage(String folderPath, String fileName) {
        return sftpServer.root().resolve(BASE_PATH.substring(1) + folderPath + "/" + fileName);
    }

    @Test
    void 파일을_옮기면_SFTP와_목록에서_옮겨지고_옮김으로_기록한다() throws Exception {
        uploadFile(folder + "/a", "계약서.pdf", "계약 내용");

        mvc.perform(post("/api/files/move").with(loggedInAs("lee"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderPath\":\"" + folder + "/a\",\"fileName\":\"계약서.pdf\",\"targetFolderPath\":\"" + folder + "/b\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newPath").value(folder + "/b/계약서.pdf"))
                .andExpect(jsonPath("$.fileCount").value(1));

        assertThat(pathInStorage(folder + "/a", "계약서.pdf")).doesNotExist();
        assertThat(pathInStorage(folder + "/b", "계약서.pdf")).hasContent("계약 내용");

        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder + "/b"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fileName").value("계약서.pdf"));
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder + "/a"))
                .andExpect(jsonPath("$", hasSize(0)));

        // 원래 폴더(/a)로 찾아도 옮겨 나간 기록이 나옴
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod()).param("folderPath", folder + "/a"))
                .andExpect(jsonPath("$[0].action").value("MOVE"))
                .andExpect(jsonPath("$[0].username").value("lee"))
                .andExpect(jsonPath("$[0].fromFolderPath").value(folder + "/a"))
                .andExpect(jsonPath("$[0].folderPath").value(folder + "/b"));
    }

    @Test
    void 폴더를_옮기면_안의_파일마다_같은_작업번호로_기록한다() throws Exception {
        uploadFile(folder + "/사진", "1.jpg", "하나");
        uploadFile(folder + "/사진/2026", "2.jpg", "둘");

        mvc.perform(post("/api/files/move").with(loggedInAs("lee"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderPath\":\"" + folder + "/사진\",\"targetFolderPath\":\"" + folder + "/보관\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newPath").value(folder + "/보관/사진"))
                .andExpect(jsonPath("$.fileCount").value(2));

        assertThat(pathInStorage(folder + "/보관/사진/2026", "2.jpg")).hasContent("둘");
        assertThat(pathInStorage(folder + "/사진", "1.jpg")).doesNotExist();

        // 하위 폴더 경로도 바뀜
        mvc.perform(get("/api/folders").with(loggedInAs("hong")).param("parentPath", folder + "/보관/사진"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].path").value(folder + "/보관/사진/2026"));
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder + "/보관/사진/2026"))
                .andExpect(jsonPath("$[0].fileName").value("2.jpg"));
        mvc.perform(get("/api/folders").with(loggedInAs("hong")).param("parentPath", folder))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].path").value(folder + "/보관"));

        // 파일마다 한 줄, 같은 작업 번호
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod())
                        .param("folderPath", folder).param("action", "MOVE"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].moveId").isNotEmpty())
                .andExpect(jsonPath("$[1].moveId").isNotEmpty());
    }

    @Test
    void 옮긴_뒤_기록을_못_남기고_끊겨도_나중에_누가_옮겼는지_채운다() throws Exception {
        String blocked = "막힘-" + folder.substring(1) + ".txt";
        uploadFile(folder + "/a", blocked, "파일 하나");
        uploadFile(folder + "/사진", "1.jpg", "하나");
        uploadFile(folder + "/사진/2026", blocked, "둘");

        // 이 이름의 기록만 저장이 안 되게 막음. 폴더는 두 파일 중 하나만 실패
        jdbc.execute("ALTER TABLE file_record ADD CONSTRAINT ck_test_block CHECK (file_name <> '" + blocked + "') NOT VALID");
        try {
            assertThat(catchThrowable(() -> move("{\"folderPath\":\"" + folder + "/a\",\"fileName\":\"" + blocked
                    + "\",\"targetFolderPath\":\"" + folder + "/b\"}"))).isNotNull();
            assertThat(catchThrowable(() -> move("{\"folderPath\":\"" + folder + "/사진\",\"targetFolderPath\":\""
                    + folder + "/b\"}"))).isNotNull();
        } finally {
            jdbc.execute("ALTER TABLE file_record DROP CONSTRAINT ck_test_block");
        }

        // 목록과 기록은 하나도 바뀌지 않음 (일부만 바뀌지도 않음). 방금 요청한 것은 마무리 작업이 건드리지 않음
        finishPendingMovesUseCase.finishPending();
        assertThat(foldersInList()).containsExactly(folder + "/a", folder + "/사진", folder + "/사진/2026");
        assertThat(moveRecords()).isEmpty();

        // 시간이 지나면 저장소를 보고 따라감. 여러 번 돌아도 한 번만
        makeMovesOld();
        finishPendingMovesUseCase.finishPending();
        finishPendingMovesUseCase.finishPending();

        assertThat(foldersInList()).containsExactly(folder + "/b", folder + "/b/사진", folder + "/b/사진/2026");
        assertThat(moveRecords()).containsExactly("kim " + folder + "/a", "kim " + folder + "/사진", "kim " + folder + "/사진/2026");
        assertThat(pathInStorage(folder + "/b", blocked)).hasContent("파일 하나");
        assertThat(pathInStorage(folder + "/b/사진/2026", blocked)).hasContent("둘");
    }

    @Test
    void 저장소에서_옮기지_못하고_끊긴_것은_옮겼다고_기록하지_않는다() throws Exception {
        uploadFile(folder + "/a", "x.txt", "내용");
        uploadFile(folder + "/사진", "1.jpg", "하나");
        TestPendingMoves.insert(jdbc, false, folder + "/a", "x.txt", folder + "/b");
        TestPendingMoves.insert(jdbc, true, folder, "사진", folder + "/b");

        finishPendingMovesUseCase.finishPending();

        assertThat(foldersInList()).containsExactly(folder + "/a", folder + "/사진");
        assertThat(moveRecords()).isEmpty();
        assertThat(pathInStorage(folder + "/a", "x.txt")).hasContent("내용");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM pending_move WHERE target_folder_path = ?",
                Integer.class, folder + "/b")).isZero();
    }

    private List<String> foldersInList() {
        return jdbc.queryForList("SELECT folder_path FROM stored_file WHERE folder_path LIKE ? ORDER BY folder_path",
                String.class, folder + "/%");
    }

    /** 옮긴 기록: "누가 원래폴더" */
    private List<String> moveRecords() {
        return jdbc.queryForList("SELECT username || ' ' || from_folder_path FROM file_record"
                + " WHERE action = 'MOVE' AND folder_path LIKE ? ORDER BY from_folder_path", String.class, folder + "/%");
    }

    private void makeMovesOld() {
        jdbc.update("UPDATE pending_move SET requested_at = now() - interval '20 minutes' WHERE target_folder_path = ?", folder + "/b");
        // 올린 것이 옮기기 요청보다 먼저이도록 함께 당김
        jdbc.update("UPDATE stored_file SET modified_at = now() - interval '1 hour' WHERE folder_path LIKE ?", folder + "/%");
    }

    @Test
    void 옮길_곳에_같은_이름이_있으면_409이고_아무것도_바뀌지_않는다() throws Exception {
        uploadFile(folder + "/a", "x.txt", "a의 것");
        uploadFile(folder + "/b", "x.txt", "b의 것");

        mvc.perform(post("/api/files/move").with(loggedInAs("lee"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderPath\":\"" + folder + "/a\",\"fileName\":\"x.txt\",\"targetFolderPath\":\"" + folder + "/b\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_EXISTS"));

        assertThat(pathInStorage(folder + "/b", "x.txt")).hasContent("b의 것");
        assertThat(pathInStorage(folder + "/a", "x.txt")).hasContent("a의 것");
    }

    @Test
    void 폴더를_자기_안으로_옮기면_400() throws Exception {
        uploadFile(folder + "/사진", "1.jpg", "하나");

        mvc.perform(post("/api/files/move").with(loggedInAs("lee"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderPath\":\"" + folder + "/사진\",\"targetFolderPath\":\"" + folder + "/사진/안\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_MOVE"));
    }

    @Test
    void 옮기기도_경로를_빠져나가는_값은_거부한다() throws Exception {
        mvc.perform(post("/api/files/move").with(loggedInAs("lee"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderPath\":\"" + folder + "\",\"fileName\":\"a.txt\",\"targetFolderPath\":\"/../etc\"}"))
                .andExpect(status().isBadRequest());
    }

    // ───────── 기간 (UTC) ─────────

    @Test
    void 기간은_UTC_시각으로_받고_다른_시간대로_적어도_같은_순간으로_본다() throws Exception {
        uploadFile(folder, "기간.txt", "내용");
        Instant now = Instant.now();

        // UTC(Z)로: 지금을 포함하는 기간 → 1건
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).param("folderPath", folder)
                        .param("from", now.minusSeconds(3600).toString())
                        .param("to", now.plusSeconds(3600).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 한국 시간(+09:00)으로 적은 같은 기간도 같은 순간이라 → 1건
        String fromKorea = now.minusSeconds(3600).atOffset(ZoneOffset.ofHours(9)).toString();
        String toKorea = now.plusSeconds(3600).atOffset(ZoneOffset.ofHours(9)).toString();
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).param("folderPath", folder)
                        .param("from", fromKorea).param("to", toKorea))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 끝(to)은 그 시각을 넣지 않음: 1시간 뒤부터 → 0건
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).param("folderPath", folder)
                        .param("from", now.plusSeconds(3600).toString())
                        .param("to", now.plusSeconds(7200).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 응답의 시각도 UTC (끝이 Z)
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin")).with(recentPeriod()).param("folderPath", folder))
                .andExpect(jsonPath("$[0].recordedAt").value(org.hamcrest.Matchers.endsWith("Z")));
    }

    @Test
    void 기간이_없거나_한_달보다_길면_검색하지_않는다() throws Exception {
        // 기간 없음 → 모든 달을 뒤지게 되므로 거절 (일반 사용자, 관리자 모두)
        mvc.perform(get("/api/records").with(loggedInAs("kim")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_RECORD_SEARCH"));
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin"))
                        .param("from", "2026-12-01T00:00:00Z"))
                .andExpect(status().isBadRequest());

        // 31일은 되고 32일은 안 됨
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin"))
                        .param("from", "2026-12-01T00:00:00Z").param("to", "2027-01-01T00:00:00Z"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/admin/records").with(loggedInAsAdmin("admin"))
                        .param("from", "2026-12-01T00:00:00Z").param("to", "2027-01-02T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("검색 기간은 최대 한 달(31일)입니다."));
    }

    // ───────── 파일 하나의 이력 ─────────

    /** 기록 한 줄을 정한 번호와 시각으로 직접 넣습니다. */
    private void insertRecord(long id, String username, String action, String folderPath, String fromFolderPath, String recordedAt) {
        jdbc.update("INSERT INTO file_record (id, username, display_name, action, folder_path, file_name, file_size, recorded_at, from_folder_path)"
                        + " VALUES (?, ?, ?, ?, ?, '이력.txt', 1, ?::timestamptz, ?)",
                id, username, username + "님", action, folderPath, recordedAt, fromFolderPath);
    }

    @Test
    void 파일_이력은_기간_없이_옮겨_나간_것까지_보이고_일반_사용자는_자기_것만_본다() throws Exception {
        uploadFile(folder + "/a", "이력.txt", "내용"); // kim
        jdbc.update("UPDATE file_record SET recorded_at = recorded_at - interval '1 hour' WHERE folder_path = ?", folder + "/a");
        uploadFile(folder + "/a", "이력.txt.bak", "이름이 비슷한 다른 파일");
        mvc.perform(post("/api/files/move").with(loggedInAs("lee"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderPath\":\"" + folder + "/a\",\"fileName\":\"이력.txt\",\"targetFolderPath\":\"" + folder + "/b\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/admin/records/file").with(loggedInAsAdmin("admin"))
                        .param("folderPath", folder + "/a").param("fileName", "이력.txt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].action").value("MOVE"))
                .andExpect(jsonPath("$[0].username").value("lee"))
                .andExpect(jsonPath("$[1].action").value("NEW"));

        // 일반 사용자는 다른 사람 아이디를 보내도 자기 것만
        mvc.perform(get("/api/records/file").with(loggedInAs("kim")).param("username", "lee")
                        .param("folderPath", folder + "/a").param("fileName", "이력.txt"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("kim"));
    }

    @Test
    void 시각이_같거나_번호와_시각의_순서가_달라도_다음_페이지에서_빠지거나_겹치지_않는다() throws Exception {
        // 번호는 뒤죽박죽(서버가 여러 대일 때), 시각이 같은 줄도 있음(폴더 옮기기), 옮겨 나간 줄도 섞임
        long start = 900_000_000_000L + Math.abs(folder.hashCode()) * 10L;
        insertRecord(start + 5, "kim", "NEW", folder, null, "2026-12-01T01:00:00Z");
        insertRecord(start + 1, "kim", "DOWNLOAD", folder, null, "2026-12-01T02:00:00Z");
        insertRecord(start + 2, "kim", "MOVE", folder + "/b", folder, "2026-12-01T02:00:00Z");
        insertRecord(start + 3, "kim", "DOWNLOAD", folder, null, "2026-12-01T02:00:00Z");
        insertRecord(start + 4, "kim", "DOWNLOAD", folder, null, "2026-12-01T03:00:00.123456Z");
        long[] expected = {start + 4, start + 3, start + 2, start + 1, start + 5};

        assertThat(readAllPages("/api/admin/records/file", "fileName", "이력.txt")).containsExactly(expected);
        assertThat(readAllPages("/api/admin/records", "from", "2026-12-01T00:00:00Z", "to", "2026-12-02T00:00:00Z"))
                .containsExactly(expected);
    }

    /** 한 번에 2개씩, 마지막 페이지까지 읽어서 번호만 모읍니다. */
    private long[] readAllPages(String path, String... params) throws Exception {
        List<Long> ids = new ArrayList<>();
        String beforeTime = null;
        for (int page = 0; page < 10; page++) {
            MockHttpServletRequestBuilder request = get(path).with(loggedInAsAdmin("admin"))
                    .param("folderPath", folder).param("size", "2");
            for (int i = 0; i < params.length; i += 2) {
                request.param(params[i], params[i + 1]);
            }
            if (beforeTime != null) {
                request.param("beforeTime", beforeTime).param("beforeId", ids.getLast().toString());
            }
            String body = mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            List<Number> pageIds = JsonPath.read(body, "$[*].id");
            if (pageIds.isEmpty()) {
                break;
            }
            for (Number id : pageIds) {
                ids.add(id.longValue());
            }
            beforeTime = JsonPath.read(body, "$[" + (pageIds.size() - 1) + "].recordedAt");
        }
        return ids.stream().mapToLong(Long::longValue).toArray();
    }

    // ───────── 폴더 권한 ─────────

    @Test
    void 허용하지_않은_폴더에서는_아무것도_못_하고_파일과_기록이_그대로다() throws Exception {
        uploadAs("kim", folder + "/비밀", "a.txt");
        TestPermissions.allow(jdbc, "guest", folder + "/공개", true, true);
        long recordsBefore = jdbc.queryForObject("select count(*) from file_record", Long.class);
        String secret = folder + "/비밀";

        mvc.perform(get("/api/files").with(loggedInAs("guest")).param("folderPath", secret))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FOLDER_ACCESS_DENIED"));
        mvc.perform(get("/api/files/content").with(loggedInAs("guest")).param("folderPath", secret).param("fileName", "a.txt"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/downloads").with(loggedInAs("guest")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderPath\":\"" + secret + "\",\"fileName\":\"a.txt\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("guest")).param("folderPath", secret).param("fileName", "a.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("덮어쓰기")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/uploads").with(loggedInAs("guest")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderPath\":\"" + secret + "\",\"fileName\":\"b.txt\",\"fileSize\":1,\"mode\":\"NORMAL\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/files").with(loggedInAs("guest")).param("folderPath", secret).param("fileName", "a.txt"))
                .andExpect(status().isForbidden());
        // 자기 폴더로 빼내기, 자기 폴더에서 밀어 넣기, 폴더째 옮기기
        moveAsGuest(secret, "a.txt", folder + "/공개").andExpect(status().isForbidden());
        uploadAs("guest", folder + "/공개", "mine.txt");
        moveAsGuest(folder + "/공개", "mine.txt", secret).andExpect(status().isForbidden());
        moveAsGuest(secret, null, folder + "/공개").andExpect(status().isForbidden());

        assertThat(Files.exists(fileInStorage("비밀/a.txt"))).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from file_record", Long.class))
                .isEqualTo(recordsBefore + 1); // guest 가 자기 폴더에 올린 것 하나뿐
    }

    @Test
    void 보기만_허용하면_하위_폴더까지_보고_받되_올리기와_삭제는_못_한다() throws Exception {
        String team = folder + "/팀/2026";
        uploadAs("kim", team + "/배너", "a.txt");
        uploadAs("kim", folder + "/팀", "위.txt");
        uploadAs("kim", folder + "/다른팀", "b.txt");
        TestPermissions.allow(jdbc, "viewer", team, false, false);

        mvc.perform(get("/api/files/content").with(loggedInAs("viewer")).param("folderPath", team + "/배너").param("fileName", "a.txt"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs("viewer")).param("folderPath", team).param("fileName", "c.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("c")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/files").with(loggedInAs("viewer")).param("folderPath", team + "/배너").param("fileName", "a.txt"))
                .andExpect(status().isForbidden());

        // 트리: 허용된 폴더로 가는 길("팀")만 보이고, 옆 폴더와 길에 있는 파일은 안 보임
        mvc.perform(get("/api/folders").with(loggedInAs("viewer")).param("parentPath", folder))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("팀"))
                .andExpect(jsonPath("$[0].fileCount").value(0));
        mvc.perform(get("/api/files").with(loggedInAs("viewer")).param("folderPath", folder + "/팀"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ───────── 파일 수, 하위 폴더 나눠서 ─────────

    @Test
    void 올리고_덮어쓰고_옮기고_지워도_적어_둔_파일_수가_실제와_같다() throws Exception {
        uploadFile(folder + "/a", "1.txt", "하나");
        uploadFile(folder + "/a", "2.txt", "둘");
        uploadFile(folder + "/a", "3.txt", "셋");
        uploadFile(folder + "/a", "1.txt", "덮어쓰기");
        assertThat(savedFileCount(folder + "/a")).isEqualTo(3);

        move("{\"folderPath\":\"" + folder + "/a\",\"fileName\":\"1.txt\",\"targetFolderPath\":\"" + folder + "/b\"}");
        mvc.perform(delete("/api/files").with(loggedInAs("kim")).param("folderPath", folder + "/a").param("fileName", "2.txt"))
                .andExpect(status().isOk());
        assertThat(savedFileCount(folder + "/a")).isEqualTo(1);
        assertThat(savedFileCount(folder + "/b")).isEqualTo(1);

        move("{\"folderPath\":\"" + folder + "/a\",\"targetFolderPath\":\"" + folder + "/b\"}");
        assertThat(savedFileCount(folder + "/b/a")).isEqualTo(1);
        assertThat(savedFileCount(folder + "/b")).isEqualTo(1);
    }

    @Test
    void 새_폴더에_여러_명이_동시에_넣어도_파일_수가_빠지지_않는다() throws Exception {
        List<Callable<Void>> saves = new ArrayList<>();
        for (int number = 0; number < 40; number++) {
            StoredFile file = new StoredFile(folder + "/동시", number + ".txt", 1, Instant.now(), "kim님");
            saves.add(() -> {
                fileCatalog.saveFile(file);
                return null;
            });
        }
        try (ExecutorService threads = Executors.newFixedThreadPool(8)) {
            for (Future<Void> save : threads.invokeAll(saves)) {
                save.get(); // 하나라도 실패했으면 여기서 오류
            }
        }
        assertThat(savedFileCount(folder + "/동시")).isEqualTo(40);
    }

    @Test
    void 틀린_파일_수는_다시_세어_고친다() throws Exception {
        uploadFile(folder, "1.txt", "하나");
        jdbc.update("update stored_folder set file_count = 99 where path = ?", folder);

        fixFileCountsUseCase.fixWrongCounts();

        assertThat(savedFileCount(folder)).isEqualTo(1);
    }

    @Test
    void 하위_폴더를_나눠서_가져오고_볼_수_없는_폴더는_페이지에도_섞이지_않는다() throws Exception {
        for (String name : List.of("가", "나", "다", "라", "마")) {
            uploadFile(folder + "/" + name, "a.txt", "내용");
        }
        TestPermissions.allow(jdbc, "pager", folder + "/나", false, false);
        TestPermissions.allow(jdbc, "pager", folder + "/라", false, false);
        TestPermissions.allow(jdbc, "pager", folder + "/마", false, false);
        TestPermissions.allow(jdbc, "pager", folder + "/아직없음", false, false);

        assertThat(folderNames("hong", null, 2)).containsExactly("가", "나");
        assertThat(folderNames("hong", "나", 2)).containsExactly("다", "라");
        assertThat(folderNames("hong", "라", 2)).containsExactly("마");

        assertThat(folderNames("pager", null, 2)).containsExactly("나", "라");
        assertThat(folderNames("pager", "라", 2)).containsExactly("마");
    }

    private long savedFileCount(String folderPath) {
        return jdbc.queryForObject("select file_count from stored_folder where path = ?", Long.class, folderPath);
    }

    private void move(String json) throws Exception {
        mvc.perform(post("/api/files/move").with(loggedInAs("kim")).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk());
    }

    private List<String> folderNames(String username, String afterName, int size) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/folders").with(loggedInAs(username))
                .param("parentPath", folder).param("size", String.valueOf(size));
        if (afterName != null) {
            request.param("afterName", afterName);
        }
        String response = mvc.perform(request).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(response, "$[*].name");
    }

    private void uploadAs(String username, String folderPath, String fileName) throws Exception {
        mvc.perform(put("/api/files").param("mode", "NORMAL").with(loggedInAs(username)).param("folderPath", folderPath).param("fileName", fileName)
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("내용")))
                .andExpect(status().isOk());
    }

    private ResultActions moveAsGuest(String folderPath, String fileName, String targetFolderPath) throws Exception {
        String fileNameJson = fileName == null ? "" : "\"fileName\":\"" + fileName + "\",";
        return mvc.perform(post("/api/files/move").with(loggedInAs("guest")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"folderPath\":\"" + folderPath + "\"," + fileNameJson + "\"targetFolderPath\":\"" + targetFolderPath + "\"}"));
    }
}
