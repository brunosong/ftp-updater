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
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 폴더·파일 목록 API와 저장소 동기화를 확인합니다.
 *
 * 가짜 SFTP 서버(TestSftpServer)의 폴더에 파일을 직접 만들거나 지워서
 * "파일질라 등으로 이 프로그램을 거치지 않고 바꾼 상황"을 흉내 냅니다.
 */
@SpringBootTest
@ActiveProfiles("test")
class FileListApiTests {

    private static final String BASE_PATH = "/cdn";

    private static TestSftpServer sftpServer;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;
    private String folder; // 테스트마다 다른 폴더 (예: /list-1a2b3c4d)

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
        folder = "/list-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // ───────── 도우미 ─────────

    private static RequestPostProcessor loggedInAs(String username) {
        return jwt().jwt(token -> token.subject(username).claim("name", username + "님"));
    }

    /** 가짜 SFTP 서버에 파일을 직접 만듭니다. (이 프로그램을 거치지 않은 파일) */
    private Path putFileDirectly(String relativePath, String content) throws IOException {
        Path file = sftpServer.root().resolve(BASE_PATH.substring(1) + folder + "/" + relativePath);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        return file;
    }

    private void sync() throws Exception {
        mvc.perform(post("/api/files/sync").with(loggedInAs("hong")))
                .andExpect(status().isOk());
    }

    /** API로 정식 업로드 (시작 → 내용 보내기) 하고 기록 번호를 돌려줍니다. */
    private long uploadThroughApi(String username, String fileName, String text) throws Exception {
        byte[] content = text.getBytes(StandardCharsets.UTF_8);
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        String body = """
                {"fileName":"%s","fileSize":%d,"fileHash":"%s","folderPath":"%s"}
                """.formatted(fileName, content.length, hash, folder);

        String response = mvc.perform(post("/api/uploads").with(loggedInAs(username))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(response.replaceAll(".*\"id\":(\\d+).*", "$1"));

        mvc.perform(put("/api/uploads/" + id + "/content").with(loggedInAs(username))
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(content))
                .andExpect(status().isOk());
        return id;
    }

    // ───────── 동기화로 가져오기 ─────────

    @Test
    void 동기화하면_저장소의_폴더와_파일이_목록에_들어온다() throws Exception {
        putFileDirectly("a.txt", "A");
        putFileDirectly("b.txt", "BB");
        putFileDirectly("sub/c.txt", "C");
        putFileDirectly(".hidden.txt", "숨김");        // 숨김 파일은 안 넣음
        putFileDirectly("@eaDir/thumb.jpg", "NAS 썸네일"); // 시놀로지 시스템 폴더도 안 넣음

        mvc.perform(post("/api/files/sync").with(loggedInAs("hong")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.addedCount").isNumber())
                .andExpect(jsonPath("$.folderCount").isNumber());

        // 맨 위 폴더 목록에 이 테스트 폴더가 있고, 파일 2개, 하위 폴더 있음
        String folderName = folder.substring(1);
        mvc.perform(get("/api/folders").with(loggedInAs("hong")).param("parentPath", "/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == '" + folderName + "')].fileCount").value(2))
                .andExpect(jsonPath("$[?(@.name == '" + folderName + "')].hasChildren").value(true));

        // 하위 폴더: sub 만 있음 (@eaDir 없음)
        mvc.perform(get("/api/folders").with(loggedInAs("hong")).param("parentPath", folder))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].path").value(folder + "/sub"))
                .andExpect(jsonPath("$[0].name").value("sub"))
                .andExpect(jsonPath("$[0].fileCount").value(1))
                .andExpect(jsonPath("$[0].hasChildren").value(false));

        // 파일: 이름순, 숨김 파일 없음, 올린 사람 기록 없음
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].fileName").value("a.txt"))
                .andExpect(jsonPath("$[1].fileName").value("b.txt"))
                .andExpect(jsonPath("$[1].fileSize").value(2))
                .andExpect(jsonPath("$[0].uploadedBy").doesNotExist());
    }

    @Test
    void 파일_목록은_이름순으로_나눠서_가져온다() throws Exception {
        for (int number = 1; number <= 5; number++) {
            putFileDirectly("file" + number + ".txt", "x");
        }
        sync();

        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder).param("size", "2"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].fileName").value("file2.txt"));

        // 다음 페이지: file2.txt 다음부터
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder)
                        .param("afterName", "file2.txt").param("size", "2"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].fileName").value("file3.txt"))
                .andExpect(jsonPath("$[1].fileName").value("file4.txt"));
    }

    // ───────── 업로드하면 목록에 바로 반영 ─────────

    @Test
    void 업로드하면_목록에_올린_사람과_함께_들어오고_동기화해도_그대로다() throws Exception {
        long uploadId = uploadThroughApi("kim", "logo.png", "로고");

        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$[0].fileName").value("logo.png"))
                .andExpect(jsonPath("$[0].uploadedBy").value("kim님"))
                .andExpect(jsonPath("$[0].lastUploadId").value(uploadId));

        // 동기화해도 "밖에서 바뀜"으로 오해하지 않음 (저장소의 수정 시각을 그대로 기록해 두었기 때문)
        sync();
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$[0].uploadedBy").value("kim님"));
    }

    @Test
    void 저장소에_이미_있던_파일을_올리면_덮어씀으로_기록된다() throws Exception {
        putFileDirectly("old.jpg", "예전 파일");
        sync();

        String body = """
                {"fileName":"old.jpg","fileSize":1,"fileHash":"%s","folderPath":"%s"}
                """.formatted("a".repeat(64), folder);
        mvc.perform(post("/api/uploads").with(loggedInAs("hong"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.action").value("OVERWRITE"));
    }

    // ───────── 이 프로그램을 거치지 않은 변경 찾기 ─────────

    @Test
    void 밖에서_바뀐_파일은_올린_사람_기록이_지워진다() throws Exception {
        uploadThroughApi("kim", "banner.jpg", "원래 배너");

        // 파일질라 등으로 몰래 바꾼 상황
        Path stored = sftpServer.root().resolve(BASE_PATH.substring(1) + folder + "/banner.jpg");
        Files.writeString(stored, "몰래 바꾼 배너 내용");
        Files.setLastModifiedTime(stored, FileTime.from(Instant.now().plusSeconds(60)));

        mvc.perform(post("/api/files/sync").with(loggedInAs("hong")))
                .andExpect(jsonPath("$.changedCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$[0].fileName").value("banner.jpg"))
                .andExpect(jsonPath("$[0].uploadedBy").doesNotExist())
                .andExpect(jsonPath("$[0].lastUploadId").doesNotExist());
    }

    @Test
    void 밖에서_지운_파일과_폴더는_목록에서_빠진다() throws Exception {
        Path file = putFileDirectly("sub/x.txt", "X");
        putFileDirectly("keep.txt", "K");
        sync();

        Files.delete(file);
        Files.delete(file.getParent());
        sync();

        mvc.perform(get("/api/folders").with(loggedInAs("hong")).param("parentPath", folder))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fileName").value("keep.txt"));
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder + "/sub"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void 업로드_중인_임시_파일은_목록에_넣지_않는다() throws Exception {
        putFileDirectly(".banner.jpg.1a2b3c4d.uploading", "전송 중");
        putFileDirectly("real.jpg", "R");
        sync();

        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$[*].fileName", not(hasItem(".banner.jpg.1a2b3c4d.uploading"))))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void 한글_이름도_그대로_목록에_나온다() throws Exception {
        putFileDirectly("공지사항/2026년 배너.jpg", "한글");
        sync();

        mvc.perform(get("/api/folders").with(loggedInAs("hong")).param("parentPath", folder))
                .andExpect(jsonPath("$[0].name").value("공지사항"));
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder + "/공지사항"))
                .andExpect(jsonPath("$[0].fileName").value("2026년 배너.jpg"));

        // 다시 동기화해도 같은 파일로 알아봄 (새로 추가하거나 바뀜으로 보지 않음)
        mvc.perform(post("/api/files/sync").with(loggedInAs("hong")))
                .andExpect(jsonPath("$.changedCount").value(0));
    }

    @Test
    void 토큰이_없으면_401() throws Exception {
        mvc.perform(get("/api/folders")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/files/sync")).andExpect(status().isUnauthorized());
    }
}
