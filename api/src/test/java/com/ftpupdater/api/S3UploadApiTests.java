package com.ftpupdater.api;

import com.jayway.jsonpath.JsonPath;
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
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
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
 * S3 방식 저장소(운영 방식)로 업로드를 확인합니다.
 *
 * Docker 로 S3 방식 저장소(RustFS)를 띄우고, 클라이언트가 하는 것처럼
 * 임시 업로드 주소(Presigned URL)로 저장소에 직접 올린 뒤 "다 올렸어요"를 알립니다.
 * (Docker 가 켜져 있어야 합니다)
 */
@SpringBootTest
@ActiveProfiles("test")
class S3UploadApiTests {

    private static final String ACCESS_KEY = "test-access-key";       // 테스트 전용 가짜 열쇠
    private static final String SECRET_KEY = "test-secret-key-1234";
    private static final String BUCKET = "test-bucket";
    private static final String BASE_PREFIX = "cdn";

    private static GenericContainer<?> s3Server;
    private static S3Client s3; // 테스트에서 저장소를 직접 들여다보거나, "파일질라로 몰래 올린 것"을 흉내 낼 때

    private final HttpClient httpClient = HttpClient.newHttpClient(); // 클라이언트 프로그램 흉내

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;
    private String folder;

    /** 서버(스프링)가 뜨기 전에 S3 저장소를 띄우고, 버킷을 만들고, 접속 정보를 설정에 넣습니다. */
    @DynamicPropertySource
    static void s3Settings(DynamicPropertyRegistry registry) {
        s3Server = new GenericContainer<>("rustfs/rustfs:latest")
                .withEnv("RUSTFS_ACCESS_KEY", ACCESS_KEY)
                .withEnv("RUSTFS_SECRET_KEY", SECRET_KEY)
                .withExposedPorts(9000)
                .waitingFor(Wait.forListeningPort());
        s3Server.start();
        String endpoint = "http://" + s3Server.getHost() + ":" + s3Server.getMappedPort(9000);

        s3 = S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(ACCESS_KEY, SECRET_KEY)))
                .forcePathStyle(true)
                .build();
        createBucketWhenReady();

        registry.add("app.storage.type", () -> "s3");
        registry.add("app.s3.endpoint", () -> endpoint);
        registry.add("app.s3.region", () -> "us-east-1");
        registry.add("app.s3.bucket", () -> BUCKET);
        registry.add("app.s3.access-key", () -> ACCESS_KEY);
        registry.add("app.s3.secret-key", () -> SECRET_KEY);
        registry.add("app.s3.base-prefix", () -> BASE_PREFIX);
        registry.add("app.s3.path-style", () -> "true");
    }

    /** 저장소가 막 떠서 아직 준비 중일 수 있어서, 몇 번 다시 시도합니다. */
    private static void createBucketWhenReady() {
        for (int attempt = 1; attempt <= 20; attempt++) {
            try {
                s3.createBucket(request -> request.bucket(BUCKET));
                return;
            } catch (RuntimeException notReadyYet) {
                sleepQuietly(500);
            }
        }
        throw new IllegalStateException("테스트용 S3 저장소가 준비되지 않았습니다.");
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @AfterAll
    static void stopS3Server() {
        s3.close();
        s3Server.stop();
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        folder = "/s3-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // ───────── 도우미 ─────────

    private static RequestPostProcessor loggedInAs(String username) {
        return jwt().jwt(token -> token.subject(username).claim("name", username + "님"));
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static String sha256(byte[] content) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    }

    private String objectKey(String fileName) {
        return BASE_PREFIX + folder + "/" + fileName;
    }

    /** ① 업로드 시작. 서버 응답(JSON 글자 그대로)을 돌려줍니다. */
    private String startUpload(String username, String fileName, byte[] content) throws Exception {
        String body = """
                {"fileName":"%s","fileSize":%d,"fileHash":"%s","folderPath":"%s"}
                """.formatted(fileName, content.length, sha256(content), folder);
        return mvc.perform(post("/api/uploads").with(loggedInAs(username))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    /** ② 클라이언트처럼: 받은 임시 주소로, 받은 머리글을 붙여서 저장소에 직접 PUT. 저장소의 응답 코드를 돌려줍니다. */
    private int putToStorage(String startResponse, byte[] content) throws Exception {
        String url = JsonPath.read(startResponse, "$.uploadTarget.url");
        Map<String, String> headers = JsonPath.read(startResponse, "$.uploadTarget.headers");

        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .PUT(HttpRequest.BodyPublishers.ofByteArray(content));
        for (Map.Entry<String, String> header : headers.entrySet()) {
            request.header(header.getKey(), header.getValue());
        }
        return httpClient.send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private static long idOf(String startResponse) {
        Number id = JsonPath.read(startResponse, "$.id");
        return id.longValue();
    }

    // ───────── 업로드 ─────────

    @Test
    void 업로드를_시작하면_저장소에_직접_올릴_임시_주소를_받는다() throws Exception {
        String response = startUpload("hong", "logo.png", bytes("PNG"));

        assertThat((Boolean) JsonPath.read(response, "$.uploadTarget.direct")).isTrue();
        String url = JsonPath.read(response, "$.uploadTarget.url");
        assertThat(url).contains(BUCKET).contains(objectKey("logo.png")).contains("X-Amz-Signature");

        // 해시와 파일 종류가 서명에 들어가서, 클라이언트는 이 머리글을 그대로 붙여야 합니다.
        Map<String, String> headers = JsonPath.read(response, "$.uploadTarget.headers");
        assertThat(headers.keySet()).anyMatch(name -> name.equalsIgnoreCase("x-amz-checksum-sha256"));
        assertThat(headers.keySet()).anyMatch(name -> name.equalsIgnoreCase("Content-Type"));
    }

    @Test
    void 임시_주소로_올리고_완료를_알리면_저장소에서_확인한_뒤_완료된다() throws Exception {
        byte[] content = bytes("배너 이미지 내용");
        String started = startUpload("hong", "banner.png", content);

        assertThat(putToStorage(started, content)).isEqualTo(200);

        mvc.perform(post("/api/uploads/" + idOf(started) + "/complete").with(loggedInAs("hong")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 저장소에 진짜 들어갔고, CDN 이 이미지로 내보낼 수 있게 파일 종류도 맞음
        HeadObjectResponse head = s3.headObject(request -> request.bucket(BUCKET).key(objectKey("banner.png")));
        assertThat(head.contentLength()).isEqualTo(content.length);
        assertThat(head.contentType()).isEqualTo("image/png");

        // 파일 목록에도 올린 사람과 함께 들어감
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$[0].fileName").value("banner.png"))
                .andExpect(jsonPath("$[0].uploadedBy").value("hong님"));
    }

    @Test
    void 알린_해시와_다른_내용은_저장소가_거부하고_기존_파일은_그대로다() throws Exception {
        byte[] original = bytes("v1");
        String first = startUpload("hong", "logo.png", original);
        putToStorage(first, original);
        mvc.perform(post("/api/uploads/" + idOf(first) + "/complete").with(loggedInAs("hong")))
                .andExpect(status().isOk());

        // 해시는 "v2" 로 알리고, 실제로는 다른 내용을 보냄
        String second = startUpload("hong", "logo.png", bytes("v2"));
        int storageStatus = putToStorage(second, bytes("깨진 내용"));
        assertThat(storageStatus).isGreaterThanOrEqualTo(400);

        // 그래도 "다 올렸어요" 라고 하면 → 서버가 확인해서 실패로 기록
        mvc.perform(post("/api/uploads/" + idOf(second) + "/complete").with(loggedInAs("hong")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CONTENT_MISMATCH"));

        byte[] stillThere = s3.getObjectAsBytes(request -> request.bucket(BUCKET).key(objectKey("logo.png"))).asByteArray();
        assertThat(stillThere).isEqualTo(original);
    }

    @Test
    void 올리지_않고_완료를_알리면_실패로_기록된다() throws Exception {
        String started = startUpload("hong", "nothing.png", bytes("A"));

        mvc.perform(post("/api/uploads/" + idOf(started) + "/complete").with(loggedInAs("hong")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FILE_NOT_IN_STORAGE"));

        mvc.perform(get("/api/uploads").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$[0].status").value("FAILED"));
    }

    @Test
    void 다른_사람의_기록은_완료할_수_없다_403() throws Exception {
        byte[] content = bytes("A");
        String started = startUpload("hong", "a.png", content);
        putToStorage(started, content);

        mvc.perform(post("/api/uploads/" + idOf(started) + "/complete").with(loggedInAs("kim")))
                .andExpect(status().isForbidden());
    }

    @Test
    void S3_저장소일_때_서버로_파일을_보내면_거부된다() throws Exception {
        byte[] content = bytes("A");
        String started = startUpload("hong", "a.png", content);

        mvc.perform(put("/api/uploads/" + idOf(started) + "/content").with(loggedInAs("hong"))
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(content))
                .andExpect(status().isBadGateway());
    }

    // ───────── 동기화 ─────────

    @Test
    void 동기화하면_버킷의_폴더와_파일이_목록에_들어오고_다시_해도_바뀜이_없다() throws Exception {
        // 이 프로그램을 거치지 않고 저장소에 바로 넣은 파일들
        s3.putObject(request -> request.bucket(BUCKET).key(objectKey("a.txt")), RequestBody.fromString("A"));
        s3.putObject(request -> request.bucket(BUCKET).key(objectKey("sub/b.txt")), RequestBody.fromString("BB"));
        s3.putObject(request -> request.bucket(BUCKET).key(objectKey(".hidden")), RequestBody.fromString("숨김"));
        // 이 프로그램으로 올린 파일
        byte[] content = bytes("정식 업로드");
        String started = startUpload("kim", "uploaded.txt", content);
        putToStorage(started, content);
        mvc.perform(post("/api/uploads/" + idOf(started) + "/complete").with(loggedInAs("kim")))
                .andExpect(status().isOk());

        mvc.perform(post("/api/files/sync").with(loggedInAs("hong"))).andExpect(status().isOk());

        mvc.perform(get("/api/folders").with(loggedInAs("hong")).param("parentPath", folder))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("sub"))
                .andExpect(jsonPath("$[0].fileCount").value(1));
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].fileName").value("a.txt"))
                .andExpect(jsonPath("$[0].uploadedBy").doesNotExist())
                .andExpect(jsonPath("$[1].fileName").value("uploaded.txt"))
                .andExpect(jsonPath("$[1].uploadedBy").value("kim님"));

        // 다시 동기화해도 바뀐 것으로 오해하지 않음
        mvc.perform(post("/api/files/sync").with(loggedInAs("hong")))
                .andExpect(jsonPath("$.changedCount").value(0))
                .andExpect(jsonPath("$.addedCount").value(0));
    }

    // ───────── 내려받기, 삭제 ─────────

    /** 시작 → 저장소에 직접 올리기 → 완료까지 한 번에 */
    private void uploadCompletely(String username, String fileName, byte[] content) throws Exception {
        String started = startUpload(username, fileName, content);
        putToStorage(started, content);
        mvc.perform(post("/api/uploads/" + idOf(started) + "/complete").with(loggedInAs(username)))
                .andExpect(status().isOk());
    }

    @Test
    void 내려받기를_준비하면_임시_주소를_받고_그_주소에서_직접_받는다() throws Exception {
        byte[] content = bytes("내려받을 이미지");
        uploadCompletely("kim", "photo.jpg", content);

        String response = mvc.perform(get("/api/files/download").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "photo.jpg"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direct").value(true))
                .andExpect(jsonPath("$.fileSize").value(content.length))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        String url = JsonPath.read(response, "$.url");
        assertThat(url).contains(objectKey("photo.jpg")).contains("X-Amz-Signature");

        // 클라이언트처럼: 로그인 토큰 없이 임시 주소에서 바로 받음
        HttpResponse<byte[]> download = httpClient.send(
                HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(download.statusCode()).isEqualTo(200);
        assertThat(download.body()).isEqualTo(content);
    }

    @Test
    void 파일을_지우면_버킷과_목록에서_사라지고_삭제_기록이_남는다() throws Exception {
        uploadCompletely("kim", "old.txt", bytes("지울 파일"));

        mvc.perform(delete("/api/files").with(loggedInAs("hong"))
                        .param("folderPath", folder).param("fileName", "old.txt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("DELETE"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.username").value("hong"));

        boolean stillInBucket = s3.listObjectsV2(request -> request.bucket(BUCKET).prefix(objectKey("old.txt")))
                .hasContents();
        assertThat(stillInBucket).isFalse();
        mvc.perform(get("/api/files").with(loggedInAs("hong")).param("folderPath", folder))
                .andExpect(jsonPath("$.length()").value(0));
    }
}
