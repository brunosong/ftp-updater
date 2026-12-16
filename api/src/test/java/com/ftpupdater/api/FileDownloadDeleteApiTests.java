package com.ftpupdater.api;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 내려받기와 삭제 API 를 SFTP 저장소로 확인합니다. (가짜 SFTP 서버 TestSftpServer 사용)
 *
 * 삭제는 업로드처럼 "누가 · 언제 · 무엇을 · 어디서" 지웠는지 기록이 남아야 합니다.
 */
@SpringBootTest
@ActiveProfiles("test")
class FileDownloadDeleteApiTests {

    private static final String BASE_PATH = "/cdn";

    private static TestSftpServer sftpServer;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;
    private String folder; // 테스트마다 다른 폴더 (예: /dl-1a2b3c4d)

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
        folder = "/dl-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // ───────── 도우미 ─────────

    private static RequestPostProcessor loggedInAs(String username) {
        return jwt().jwt(token -> token.subject(username).claim("name", username + "님"));
    }

    /** 가짜 SFTP 서버 안에서 이 테스트 폴더의 파일 위치 */
    private Path fileInStorage(String fileName) {
        return sftpServer.root().resolve(BASE_PATH.substring(1) + folder + "/" + fileName);
    }

    /** API로 정식 업로드 (시작 → 내용 보내기). 업로드 응답(JSON)을 돌려줍니다. */
    private String uploadThroughApi(String username, String fileName, byte[] content) throws Exception {
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        String body = """
                {"fileName":"%s","fileSize":%d,"fileHash":"%s","folderPath":"%s"}
                """.formatted(fileName, content.length, hash, folder);

        String response = mvc.perform(post("/api/uploads").with(loggedInAs(username))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        long id = Long.parseLong(response.replaceAll(".*\"id\":(\\d+).*", "$1"));

        return mvc.perform(put("/api/uploads/" + id + "/content").with(loggedInAs(username))
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(content))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    // ───────── 내려받기 ─────────

    @Test
    void 내려받기를_준비하면_크기와_서버_주소를_받고_그_주소에서_같은_내용을_받는다() throws Exception {
        byte[] content = "내려받을 파일 내용".getBytes(StandardCharsets.UTF_8);
        uploadThroughApi("kim", "report 1.txt", content);

        // ① 준비: SFTP 는 이 서버에서 받음 (direct=false)
        mvc.perform(get("/api/files/download").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "report 1.txt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileSize").value(content.length))
                .andExpect(jsonPath("$.direct").value(false))
                .andExpect(jsonPath("$.url").value("/api/files/content?folderPath=" + folder.replace("/", "%2F")
                        + "&fileName=report%201.txt"));

        // ② 내용: 올린 것과 똑같음 (올린 사람이 아니어도 받을 수 있음)
        byte[] received = mvc.perform(get("/api/files/content").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "report 1.txt"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(received).isEqualTo(content);
    }

    @Test
    void 없는_파일을_내려받으려_하면_404() throws Exception {
        mvc.perform(get("/api/files/download").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "nothing.txt"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FILE_NOT_FOUND"));

        mvc.perform(get("/api/files/content").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "nothing.txt"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FILE_NOT_FOUND"));
    }

    @Test
    void 저장소_밖으로_빠져나가는_경로는_거부된다_400() throws Exception {
        mvc.perform(get("/api/files/content").with(loggedInAs("hong"))
                        .param("folderPath", "/../..").param("fileName", "passwd"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        mvc.perform(delete("/api/files").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", ".."))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 로그인하지_않으면_내려받거나_지울_수_없다() throws Exception {
        mvc.perform(get("/api/files/download").param("folderPath", folder).param("fileName", "a.txt"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/files").param("folderPath", folder).param("fileName", "a.txt"))
                .andExpect(status().isUnauthorized());
    }

    // ───────── 삭제 ─────────

    @Test
    void 파일을_지우면_저장소와_목록에서_사라지고_누가_지웠는지_기록이_남는다() throws Exception {
        uploadThroughApi("kim", "old-banner.png", "배너".getBytes(StandardCharsets.UTF_8));
        assertThat(Files.exists(fileInStorage("old-banner.png"))).isTrue();

        // hong 이 지움 (올린 사람이 아니어도 지울 수 있고, 지운 사람으로 기록됨)
        mvc.perform(delete("/api/files").with(loggedInAs("hong"))
                        .header("X-Client-Version", "1.2.3")
                        .param("folderPath", folder).param("fileName", "old-banner.png"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("DELETE"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.username").value("hong"))
                .andExpect(jsonPath("$.displayName").value("hong님"))
                .andExpect(jsonPath("$.fileSize").value(6))
                .andExpect(jsonPath("$.clientVersion").value("1.2.3"))
                .andExpect(jsonPath("$.finishedAt").isNotEmpty());

        // 저장소와 목록에서 사라짐
        assertThat(Files.exists(fileInStorage("old-banner.png"))).isFalse();
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$.length()").value(0));

        // 기록 검색: 최근 것(삭제)부터, 그 전에 kim 의 업로드
        mvc.perform(get("/api/uploads").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].action").value("DELETE"))
                .andExpect(jsonPath("$[0].username").value("hong"))
                .andExpect(jsonPath("$[1].action").value("NEW"))
                .andExpect(jsonPath("$[1].username").value("kim"));
    }

    @Test
    void 없는_파일을_지우려_하면_404이고_기록은_남지_않는다() throws Exception {
        mvc.perform(delete("/api/files").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "nothing.txt"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FILE_NOT_FOUND"));

        mvc.perform(get("/api/uploads").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 지운_파일을_다시_올리면_덮어씀이_아니라_새로_올림이다() throws Exception {
        byte[] content = "v1".getBytes(StandardCharsets.UTF_8);
        uploadThroughApi("kim", "logo.png", content);
        mvc.perform(delete("/api/files").with(loggedInAs("kim"))
                        .param("folderPath", folder).param("fileName", "logo.png"))
                .andExpect(status().isOk());

        String uploaded = uploadThroughApi("kim", "logo.png", content);
        assertThat(uploaded).contains("\"action\":\"NEW\"");
    }
}
