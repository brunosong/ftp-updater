package com.ftpupdater.api;

import com.ftpupdater.api.file.application.port.in.FinishPendingMovesUseCase;
import com.ftpupdater.api.file.application.port.out.FileStoragePort;
import com.ftpupdater.api.upload.application.port.in.CleanUpPendingUploadsUseCase;
import com.ftpupdater.api.upload.application.port.in.FinishStuckUploadsUseCase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 직접 올리기(S3 허가증 주소)를 실제 저장소로 확인합니다.
 * 확인하는 것: 기록이 빠지거나 틀리는 경우, 남의 올리기 가로채기, 완료 전에 진짜 파일이 바뀌는 경우, 정리.
 *
 * 저장소: 도커 ftpupdater-seaweedfs (localhost:8334) 의 테스트 전용 버킷 ftpupdater-test (dev/docker-compose.yml 이 만듦)
 * 키: application-local.yaml 의 app.s3.access-key / secret-key 두 값만 꺼내 씁니다. (비밀값을 테스트 설정에 넣지 않으려고)
 *     그 파일이나 키가 없으면 이 테스트는 건너뜁니다.
 */
@SpringBootTest(properties = "app.storage.type=s3")
@ActiveProfiles("test")
@EnabledIf("hasS3Keys")
class S3DirectUploadApiTests {

    private static final Path LOCAL_SETTINGS = Path.of("src/main/resources/application-local.yaml");

    private final HttpClient storageHttp = HttpClient.newHttpClient(); // 앱처럼 저장소에 직접 보내는 용도

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CleanUpPendingUploadsUseCase cleanUpPendingUploadsUseCase;

    @Autowired
    private FinishStuckUploadsUseCase finishStuckUploadsUseCase;

    @Autowired
    private FinishPendingMovesUseCase finishPendingMovesUseCase;

    @Autowired
    private FileStoragePort fileStorage;

    private MockMvc mvc;
    private String folder; // 테스트마다 다른 폴더, 테스트끼리 섞이지 않게

    static boolean hasS3Keys() {
        Properties local = loadLocalSettings();
        return local.getProperty("app.s3.access-key") != null && local.getProperty("app.s3.secret-key") != null;
    }

    private static Properties loadLocalSettings() {
        if (!Files.exists(LOCAL_SETTINGS)) {
            return new Properties();
        }
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new FileSystemResource(LOCAL_SETTINGS));
        return yaml.getObject();
    }

    @DynamicPropertySource
    static void s3Settings(DynamicPropertyRegistry registry) {
        Properties local = loadLocalSettings();
        registry.add("app.s3.endpoint", () -> "http://localhost:8334");
        registry.add("app.s3.bucket", () -> "ftpupdater-test");
        registry.add("app.s3.access-key", () -> local.getProperty("app.s3.access-key"));
        registry.add("app.s3.secret-key", () -> local.getProperty("app.s3.secret-key"));
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        TestPermissions.allowEverything(jdbc, "kim", "lee", "hong", "park", "boss");
        folder = "/s3-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // ───────── 도우미 ─────────

    private static RequestPostProcessor loggedInAs(String username) {
        return jwt().jwt(token -> token.subject(username).claim("name", username + "님"));
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    /** 올리기 시작 → (업로드 번호, 허가증 주소) */
    private String[] start(String username, String fileName, long fileSize) throws Exception {
        String body = "{\"folderPath\":\"" + folder + "\",\"fileName\":\"" + fileName + "\",\"fileSize\":" + fileSize + ",\"mode\":\"NORMAL\"}";
        String response = mvc.perform(post("/api/uploads").with(loggedInAs(username))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direct").value(true))
                .andReturn().getResponse().getContentAsString();
        String uploadId = JsonPath.read(response, "$.uploadId");
        String uploadUrl = JsonPath.read(response, "$.uploadUrl");
        return new String[]{uploadId, uploadUrl};
    }

    /** 앱이 하듯이 허가증 주소로 저장소에 직접 PUT. 저장소의 응답 코드를 돌려줌 */
    private int putToStorage(String uploadUrl, byte[] content) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(uploadUrl))
                .PUT(HttpRequest.BodyPublishers.ofByteArray(content))
                .build();
        return storageHttp.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    /** 이 테스트 폴더의 올리기 기록 수 (NEW, OVERWRITE. 내려받기 기록은 빼고) */
    private int recordCount() {
        return jdbc.queryForObject("select count(*) from file_record where folder_path = ? and action in ('NEW', 'OVERWRITE')",
                Integer.class, folder);
    }

    /** 앱이 하듯이 올리기 시작 → 저장소에 PUT → 완료 */
    private void uploadDirect(String username, String fileName, byte[] content) throws Exception {
        String[] upload = start(username, fileName, content.length);
        assertThat(putToStorage(upload[1], content)).isEqualTo(200);
        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs(username)))
                .andExpect(status().isOk());
    }

    /** 이 테스트 폴더의 내려받기 기록 수 */
    private int downloadRecordCount() {
        return jdbc.queryForObject("select count(*) from file_record where folder_path = ? and action = 'DOWNLOAD'",
                Integer.class, folder);
    }

    // ───────── 시험 ─────────

    @Test
    void 직접_내려받기는_주소를_내줄_때_누가_받았는지_기록하고_그_주소로_받은_내용이_맞다() throws Exception {
        uploadDirect("kim", "보고서.txt", bytes("내려받을 내용"));

        String body = "{\"folderPath\":\"" + folder + "\",\"fileName\":\"보고서.txt\"}";
        String response = mvc.perform(post("/api/downloads").with(loggedInAs("hong"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direct").value(true))
                .andExpect(jsonPath("$.fileSize").value(bytes("내려받을 내용").length))
                .andReturn().getResponse().getContentAsString();

        // 기록: 누가(토큰의 hong), 무엇을
        assertThat(downloadRecordCount()).isEqualTo(1);
        assertThat(jdbc.queryForObject("select username from file_record where folder_path = ? and action = 'DOWNLOAD'",
                String.class, folder)).isEqualTo("hong");

        // 앱이 하듯이 주소로 저장소에서 바로 받기
        String downloadUrl = JsonPath.read(response, "$.downloadUrl");
        HttpResponse<byte[]> downloaded = storageHttp.send(HttpRequest.newBuilder(URI.create(downloadUrl)).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(downloaded.statusCode()).isEqualTo(200);
        assertThat(downloaded.body()).isEqualTo(bytes("내려받을 내용"));
    }

    @Test
    void 목록에_없는_파일은_내려받기_주소를_주지_않고_기록하지_않는다() throws Exception {
        String body = "{\"folderPath\":\"" + folder + "\",\"fileName\":\"없는 파일.txt\"}";
        mvc.perform(post("/api/downloads").with(loggedInAs("hong"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());

        assertThat(downloadRecordCount()).isZero();
    }

    @Test
    void 저장소에_직접_올리고_완료하면_진짜_자리에_들어가고_기록에_남는다() throws Exception {
        String[] upload = start("kim", "배포 파일.txt", bytes("직접 올린 내용").length);

        assertThat(putToStorage(upload[1], bytes("직접 올린 내용"))).isEqualTo(200);

        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs("kim"))
                        .header("X-Client-Version", "2.0.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("NEW"))
                .andExpect(jsonPath("$.username").value("kim"))        // 누가: 토큰에서
                .andExpect(jsonPath("$.folderPath").value(folder))
                .andExpect(jsonPath("$.fileName").value("배포 파일.txt"))
                .andExpect(jsonPath("$.fileSize").value(bytes("직접 올린 내용").length))
                .andExpect(jsonPath("$.clientVersion").value("2.0.0"));

        // 목록에 보이고, 내려받으면 올린 내용
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$[0].fileName").value("배포 파일.txt"))
                .andExpect(jsonPath("$[0].uploadedBy").value("kim님"));
        mvc.perform(get("/api/files/content").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "배포 파일.txt"))
                .andExpect(status().isOk())
                .andExpect(content().bytes(bytes("직접 올린 내용")));
    }

    @Test
    void 완료를_알리지_않으면_진짜_파일은_바뀌지_않는다() throws Exception {
        // 처음 것을 올려 둠
        String[] first = start("kim", "a.txt", bytes("처음").length);
        putToStorage(first[1], bytes("처음"));
        mvc.perform(post("/api/uploads/" + first[0] + "/complete").with(loggedInAs("kim")))
                .andExpect(status().isOk());

        // 같은 이름으로 다시 올리지만 완료를 알리지 않음
        String[] second = start("kim", "a.txt", bytes("몰래 바꾼 내용").length);
        assertThat(putToStorage(second[1], bytes("몰래 바꾼 내용"))).isEqualTo(200);

        // 진짜 파일은 그대로, 올리기 기록도 처음 것 하나뿐
        mvc.perform(get("/api/files/content").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "a.txt"))
                .andExpect(content().bytes(bytes("처음")));
        assertThat(recordCount()).isEqualTo(1);
    }

    @Test
    void 다른_사람은_내_올리기를_완료할_수_없다() throws Exception {
        String[] upload = start("kim", "a.txt", bytes("김의 파일").length);
        putToStorage(upload[1], bytes("김의 파일"));

        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs("hong")))
                .andExpect(status().isForbidden());
        assertThat(recordCount()).isZero();

        // 시작한 사람은 완료할 수 있고, 기록의 "누가"는 시작한 사람
        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs("kim")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("kim"));
    }

    @Test
    void 올리기_전에_완료를_알리면_거부하고_기록하지_않는다_올린_뒤에는_된다() throws Exception {
        String[] upload = start("kim", "a.txt", bytes("내용").length);

        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs("kim")))
                .andExpect(status().isConflict());
        assertThat(recordCount()).isZero();

        putToStorage(upload[1], bytes("내용"));
        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs("kim")))
                .andExpect(status().isOk());

        // 같은 완료를 한 번 더 보내도 기록은 하나
        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs("kim")))
                .andExpect(status().isNotFound());
        assertThat(recordCount()).isEqualTo(1);
    }

    @Test
    void 알려_준_크기와_다른_내용은_저장소가_받지_않는다() throws Exception {
        String[] upload = start("kim", "a.txt", 5);

        int storageStatus = putToStorage(upload[1], bytes("다섯 바이트보다 훨씬 긴 내용"));

        assertThat(storageStatus).isEqualTo(403); // 크기(Content-Length)가 서명에 묶여 있음
        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs("kim")))
                .andExpect(status().isConflict());
        assertThat(recordCount()).isZero();
    }

    @Test
    void 기한이_지난_올리기는_정리되고_완료할_수_없다() throws Exception {
        String[] upload = start("kim", "a.txt", bytes("내용").length);
        putToStorage(upload[1], bytes("내용"));
        jdbc.update("update pending_upload set expires_at = now() - interval '1 hour' where upload_id = ?", upload[0]);

        int cleanedCount = cleanUpPendingUploadsUseCase.cleanUpExpired();

        assertThat(cleanedCount).isGreaterThanOrEqualTo(1);
        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs("kim")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/files").with(loggedInAs("kim")).param("folderPath", folder))
                .andExpect(jsonPath("$").isEmpty());
        assertThat(recordCount()).isZero();
    }

    @Test
    void 올리는_사이에_권한을_빼면_완료하지_못한다() throws Exception {
        TestPermissions.allow(jdbc, "leaving", folder, true, false);
        String[] upload = start("leaving", "a.txt", 3);
        assertThat(putToStorage(upload[1], bytes("abc"))).isEqualTo(200);

        TestPermissions.removeAll(jdbc, "leaving");
        mvc.perform(post("/api/uploads/" + upload[0] + "/complete").with(loggedInAs("leaving")))
                .andExpect(status().isForbidden());
        assertThat(recordCount()).isZero();
    }

    // ───────── 마무리하다 멈춘 올리기 ─────────

    @Test
    void 파일을_옮긴_뒤_기록을_못_남기고_끊겨도_나중에_누가_올렸는지_채운다() throws Exception {
        String fileName = "끊김-" + folder.substring(1) + ".txt";
        String[] upload = start("kim", fileName, bytes("올린 내용").length);
        putToStorage(upload[1], bytes("올린 내용"));

        // 이 파일의 기록만 저장이 안 되게 막아서 "진짜 자리로 옮겼는데 기록을 못 남김"을 만듭니다.
        jdbc.execute("ALTER TABLE file_record ADD CONSTRAINT ck_test_block CHECK (file_name <> '" + fileName + "') NOT VALID");
        try {
            assertThat(catchThrowable(() -> mvc.perform(post("/api/uploads/" + upload[0] + "/complete")
                    .with(loggedInAs("kim")).header("X-Client-Version", "2.0.0")).andExpect(status().isOk()))).isNotNull();
        } finally {
            jdbc.execute("ALTER TABLE file_record DROP CONSTRAINT ck_test_block");
        }

        // 방금 시작한 것은 건드리지 않고, 기한이 지나도 "올리다 만 것"으로 보고 버리지 않음
        jdbc.update("update pending_upload set expires_at = now() - interval '1 hour' where upload_id = ?", upload[0]);
        cleanUpPendingUploadsUseCase.cleanUpExpired();
        finishStuckUploadsUseCase.finishStuck();
        assertThat(recordCount()).isZero();

        // 시간이 지나면 채움. 여러 번 돌아도 한 줄만
        makeFinishingOld(upload[0]);
        finishStuckUploadsUseCase.finishStuck();
        finishStuckUploadsUseCase.finishStuck();

        assertThat(jdbc.queryForList("select username || ' ' || display_name || ' ' || action || ' ' || client_version"
                + " from file_record where folder_path = ?", String.class, folder)).containsExactly("kim kim님 NEW 2.0.0");
        assertThat(contentOf(fileName)).isEqualTo(bytes("올린 내용"));
    }

    @Test
    void 진짜_자리로_옮기기_전에_끊긴_올리기는_이어서_끝낸다() throws Exception {
        String[] upload = start("kim", "a.txt", bytes("내용").length);
        putToStorage(upload[1], bytes("내용"));
        markFinishing(upload[0], "NEW");

        finishStuckUploadsUseCase.finishStuck();

        assertThat(recordCount()).isEqualTo(1);
        assertThat(contentOf("a.txt")).isEqualTo(bytes("내용"));
    }

    @Test
    void 멈춘_사이에_다른_사람이_새로_올렸으면_옛_파일로_덮어쓰지_않는다() throws Exception {
        String[] stuck = start("kim", "a.txt", bytes("옛 내용").length);
        putToStorage(stuck[1], bytes("옛 내용"));
        markFinishing(stuck[0], "NEW");
        uploadDirect("lee", "a.txt", bytes("새 내용입니다"));

        finishStuckUploadsUseCase.finishStuck();

        assertThat(contentOf("a.txt")).isEqualTo(bytes("새 내용입니다"));
        assertThat(jdbc.queryForList("select username from file_record where folder_path = ? and action in ('NEW', 'OVERWRITE')",
                String.class, folder)).containsExactly("lee");
        assertThat(jdbc.queryForObject("select count(*) from pending_upload where upload_id = ?", Integer.class, stuck[0])).isZero();
    }

    // ───────── 끊긴 옮기기 (S3 는 폴더를 파일 하나씩 옮겨서 일부만 옮겨질 수 있음) ─────────

    @Test
    void 일부만_옮겨지고_끊긴_폴더는_마저_옮기고_기록한다() throws Exception {
        String top = folder;
        folder = top + "/사진";
        uploadDirect("kim", "1.jpg", bytes("하나"));
        uploadDirect("kim", "2.jpg", bytes("둘둘"));
        TestPendingMoves.insert(jdbc, true, top, "사진", top + "/보관");
        fileStorage.move(folder, "1.jpg", top + "/보관/사진"); // 하나만 옮기고 끊김

        finishPendingMovesUseCase.finishPending();

        folder = top + "/보관/사진";
        assertThat(contentOf("1.jpg")).isEqualTo(bytes("하나"));
        assertThat(contentOf("2.jpg")).isEqualTo(bytes("둘둘"));
        assertThat(moveRecordCount()).isEqualTo(2);
    }

    @Test
    void 끊긴_파일을_사용자가_다시_옮겨도_기록은_한_줄이다() throws Exception {
        String top = folder;
        folder = top + "/a";
        uploadDirect("kim", "x.txt", bytes("내용"));
        TestPendingMoves.insert(jdbc, false, folder, "x.txt", top + "/b");
        fileStorage.move(folder, "x.txt", top + "/b"); // 저장소에서만 옮기고 끊김

        mvc.perform(post("/api/files/move").with(loggedInAs("lee")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"folderPath\":\"" + folder + "\",\"fileName\":\"x.txt\",\"targetFolderPath\":\"" + top + "/b\"}"))
                .andExpect(status().isOk());
        finishPendingMovesUseCase.finishPending();

        folder = top + "/b";
        assertThat(contentOf("x.txt")).isEqualTo(bytes("내용"));
        assertThat(moveRecordCount()).isEqualTo(1);
    }

    private int moveRecordCount() {
        return jdbc.queryForObject("select count(*) from file_record where folder_path = ? and action = 'MOVE' and username = 'lee'",
                Integer.class, folder);
    }

    /** 완료를 알린 직후(진짜 자리로 옮기기 전)에 서버가 꺼진 것처럼 만듭니다. */
    private void markFinishing(String uploadId, String action) {
        jdbc.update("update pending_upload set display_name = username || '님', action = ?, finishing_at = now() where upload_id = ?",
                action, uploadId);
        makeFinishingOld(uploadId);
    }

    /** 20분 전에 마무리를 시작한 것처럼 바꿉니다. */
    private void makeFinishingOld(String uploadId) {
        jdbc.update("update pending_upload set finishing_at = now() - interval '20 minutes' where upload_id = ?", uploadId);
    }

    /** 서버로 내려받은 내용 (목록에 있고 저장소에도 있어야 함) */
    private byte[] contentOf(String fileName) throws Exception {
        return mvc.perform(get("/api/files/content").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", fileName))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
    }
}
