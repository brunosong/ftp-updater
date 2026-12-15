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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 서버 전체를 띄워서 업로드 API가 제대로 동작하는지 확인합니다.
 *
 * - 가짜 SFTP 서버(TestSftpServer)를 띄워서, 파일이 실제로 SFTP 에 저장되는지까지 확인합니다.
 * - 로그인 대신 jwt() 로 "이 사람이 로그인했다"고 흉내 냅니다.
 * - 테스트끼리 기록이 섞이지 않게, 테스트마다 다른 폴더(/test-무작위)를 씁니다.
 */
@SpringBootTest
@ActiveProfiles("test")
class UploadRecordApiTests {

    /** SFTP 서버 안에서 올릴 맨 위 폴더 (설정 app.sftp.base-path) */
    private static final String BASE_PATH = "/cdn";

    private static TestSftpServer sftpServer;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;
    private String folder;

    /** 서버(스프링)가 뜨기 전에 가짜 SFTP 서버를 띄우고, 그 접속 정보를 설정에 넣습니다. */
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
        folder = "/test-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // ───────── 도우미 ─────────

    /** 이 사람으로 로그인한 것처럼 요청에 토큰을 붙입니다. */
    private static RequestPostProcessor loggedInAs(String username) {
        return jwt().jwt(token -> token.subject(username).claim("name", username + "님"));
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String sha256(byte[] content) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    }

    private String startBody(String fileName, byte[] content) throws Exception {
        return """
                {"fileName":"%s","fileSize":%d,"fileHash":"%s","folderPath":"%s"}
                """.formatted(fileName, content.length, sha256(content), folder);
    }

    /** ① 업로드를 시작하고 기록 번호를 돌려줍니다. */
    private long startUpload(String username, String fileName, byte[] content) throws Exception {
        String response = mvc.perform(post("/api/uploads").with(loggedInAs(username))
                        .contentType(MediaType.APPLICATION_JSON).content(startBody(fileName, content)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        // 응답 {"id":123,...} 에서 id 숫자만 꺼냅니다.
        String id = response.replaceAll(".*\"id\":(\\d+).*", "$1");
        return Long.parseLong(id);
    }

    /** ② 파일 내용을 보냅니다. */
    private ResultActions sendContent(String username, long uploadId, byte[] content) throws Exception {
        return mvc.perform(put("/api/uploads/" + uploadId + "/content").with(loggedInAs(username))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content(content));
    }

    /** SFTP 서버에 실제로 저장된 파일 (가짜 SFTP 서버의 임시 폴더 안) */
    private Path storedFile(String fileName) {
        return sftpServer.root().resolve(BASE_PATH.substring(1)).resolve(folder.substring(1)).resolve(fileName);
    }

    /** 그 폴더에 있는 파일 이름들 (임시 파일이 남았는지 확인용) */
    private List<String> filesInFolder() throws IOException {
        Path directory = sftpServer.root().resolve(BASE_PATH.substring(1)).resolve(folder.substring(1));
        if (!Files.exists(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(path -> path.getFileName().toString()).sorted().toList();
        }
    }

    // ───────── 업로드 시작 ─────────

    @Test
    void 업로드를_시작하면_누가_어디서_올렸는지_서버가_기록한다() throws Exception {
        mvc.perform(post("/api/uploads").with(loggedInAs("hong"))
                        .header("X-Client-Version", "1.2.3")
                        .contentType(MediaType.APPLICATION_JSON).content(startBody("banner.jpg", bytes("A"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.username").value("hong"))
                .andExpect(jsonPath("$.displayName").value("hong님"))
                .andExpect(jsonPath("$.folderPath").value(folder))
                .andExpect(jsonPath("$.action").value("NEW"))
                .andExpect(jsonPath("$.status").value("UPLOADING"))
                .andExpect(jsonPath("$.clientIp").value("127.0.0.1"))
                .andExpect(jsonPath("$.clientVersion").value("1.2.3"))
                .andExpect(jsonPath("$.startedAt").isNotEmpty())
                // SFTP 저장소: 파일은 이 서버로 보내라고 알려줌
                .andExpect(jsonPath("$.uploadTarget.direct").value(false))
                .andExpect(jsonPath("$.uploadTarget.url").value(org.hamcrest.Matchers.endsWith("/content")));
    }

    @Test
    void 해시_모양이_틀리면_400() throws Exception {
        String body = """
                {"fileName":"a.jpg","fileSize":1,"fileHash":"not-a-hash","folderPath":"%s"}
                """.formatted(folder);

        mvc.perform(post("/api/uploads").with(loggedInAs("hong"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 폴더나_파일_이름에_점점이_있으면_400() throws Exception {
        String hash = sha256(bytes("A"));
        String[] badBodies = {
                "{\"fileName\":\"a.jpg\",\"fileSize\":1,\"fileHash\":\"" + hash + "\",\"folderPath\":\"/images/../..\"}",
                "{\"fileName\":\"a.jpg\",\"fileSize\":1,\"fileHash\":\"" + hash + "\",\"folderPath\":\"/..\"}",
                "{\"fileName\":\"..\",\"fileSize\":1,\"fileHash\":\"" + hash + "\",\"folderPath\":\"/images\"}",
                "{\"fileName\":\"a.jpg\",\"fileSize\":1,\"fileHash\":\"" + hash + "\",\"folderPath\":\"/images\\\\..\"}"
        };

        for (String body : badBodies) {
            mvc.perform(post("/api/uploads").with(loggedInAs("hong"))
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void 토큰이_없으면_401() throws Exception {
        mvc.perform(post("/api/uploads").contentType(MediaType.APPLICATION_JSON).content(startBody("a.jpg", bytes("A"))))
                .andExpect(status().isUnauthorized());
    }

    // ───────── 파일 보내기 → SFTP 저장 ─────────

    @Test
    void 파일을_보내면_SFTP에_저장되고_완료로_기록된다() throws Exception {
        byte[] content = bytes("배너 이미지 내용");
        long id = startUpload("hong", "banner.jpg", content);

        sendContent("hong", id, content)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.finishedAt").isNotEmpty());

        assertThat(storedFile("banner.jpg")).hasBinaryContent(content);
        assertThat(filesInFolder()).containsExactly("banner.jpg"); // 임시 파일이 남지 않음
    }

    @Test
    void 같은_이름으로_다시_올리면_덮어씀으로_기록되고_파일이_바뀐다() throws Exception {
        long firstId = startUpload("hong", "logo.png", bytes("v1"));
        sendContent("hong", firstId, bytes("v1")).andExpect(status().isOk());

        byte[] newContent = bytes("v2 - 바뀐 로고");
        String response = mvc.perform(post("/api/uploads").with(loggedInAs("kim"))
                        .contentType(MediaType.APPLICATION_JSON).content(startBody("logo.png", newContent)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.action").value("OVERWRITE"))
                .andReturn().getResponse().getContentAsString();
        long secondId = Long.parseLong(response.replaceAll(".*\"id\":(\\d+).*", "$1"));

        sendContent("kim", secondId, newContent).andExpect(status().isOk());
        assertThat(storedFile("logo.png")).hasBinaryContent(newContent);
    }

    @Test
    void 받은_내용이_알린_해시와_다르면_저장하지_않고_실패로_기록한다() throws Exception {
        long id = startUpload("hong", "a.jpg", bytes("원래 알린 내용"));

        sendContent("hong", id, bytes("다른 내용"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CONTENT_MISMATCH"));

        assertThat(storedFile("a.jpg")).doesNotExist();
        assertThat(filesInFolder()).isEmpty(); // 임시 파일도 지워짐
        mvc.perform(get("/api/uploads").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$[0].status").value("FAILED"))
                .andExpect(jsonPath("$[0].failReason").isNotEmpty());
    }

    @Test
    void 같은_이름_파일이_있을_때_내용이_틀리면_기존_파일은_그대로_둔다() throws Exception {
        long firstId = startUpload("hong", "logo.png", bytes("v1"));
        sendContent("hong", firstId, bytes("v1")).andExpect(status().isOk());

        long secondId = startUpload("hong", "logo.png", bytes("v2"));
        sendContent("hong", secondId, bytes("깨진 내용")).andExpect(status().isBadRequest());

        assertThat(storedFile("logo.png")).hasBinaryContent(bytes("v1"));
    }

    @Test
    void 다른_사람의_기록에는_파일을_보낼_수_없다_403() throws Exception {
        byte[] content = bytes("A");
        long id = startUpload("hong", "a.jpg", content);

        sendContent("kim", id, content)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_UPLOAD_OWNER"));
        assertThat(storedFile("a.jpg")).doesNotExist();
    }

    @Test
    void 이미_끝난_기록에는_파일을_보낼_수_없다_409() throws Exception {
        byte[] content = bytes("A");
        long id = startUpload("hong", "a.jpg", content);
        sendContent("hong", id, content).andExpect(status().isOk());

        sendContent("hong", id, content)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UPLOAD_ALREADY_FINISHED"));
    }

    @Test
    void 없는_기록은_404() throws Exception {
        sendContent("hong", 99999999, bytes("A"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("UPLOAD_NOT_FOUND"));
    }

    @Test
    void 클라이언트가_실패를_알리면_이유와_함께_실패로_기록된다() throws Exception {
        long id = startUpload("hong", "a.jpg", bytes("A"));

        mvc.perform(post("/api/uploads/" + id + "/fail").with(loggedInAs("hong"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"내 PC에서 파일을 열 수 없음\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.failReason").value("내 PC에서 파일을 열 수 없음"));
    }

    // ───────── 기록 검색 ─────────

    @Test
    void 사람과_폴더로_검색하면_최근_것부터_나온다() throws Exception {
        long first = startUpload("hong", "1.jpg", bytes("1"));
        long second = startUpload("hong", "2.jpg", bytes("2"));
        startUpload("kim", "3.jpg", bytes("3"));

        mvc.perform(get("/api/uploads").with(loggedInAs("hong"))
                        .param("username", "hong").param("folderPath", folder))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[1].id").value(first));
    }

    @Test
    void 상위_폴더로_검색하면_하위_폴더_기록도_나온다() throws Exception {
        startUpload("hong", "top.jpg", bytes("1"));
        String parentFolder = folder;
        folder = parentFolder + "/sub";
        startUpload("hong", "child.jpg", bytes("2"));

        mvc.perform(get("/api/uploads").with(loggedInAs("hong")).param("folderPath", parentFolder))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void beforeId_로_다음_페이지를_가져온다() throws Exception {
        long first = startUpload("hong", "1.jpg", bytes("1"));
        startUpload("hong", "2.jpg", bytes("2"));
        long third = startUpload("hong", "3.jpg", bytes("3"));

        // 첫 페이지 2건: 3번, 2번
        mvc.perform(get("/api/uploads").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("size", "2"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(third));

        // 다음 페이지: 2번보다 작은 것 → 1번
        mvc.perform(get("/api/uploads").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("beforeId", String.valueOf(first + 1)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(first));
    }

    @Test
    void 파일_이름_검색에서_밑줄은_글자_그대로_찾는다() throws Exception {
        startUpload("hong", "a_b.jpg", bytes("1"));
        startUpload("hong", "axb.jpg", bytes("2"));

        mvc.perform(get("/api/uploads").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "A_B"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fileName").value("a_b.jpg"));
    }

    @Test
    void 날짜_모양이_틀리면_400() throws Exception {
        mvc.perform(get("/api/uploads").with(loggedInAs("hong")).param("from", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
