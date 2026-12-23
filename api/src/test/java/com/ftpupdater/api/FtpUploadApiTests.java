package com.ftpupdater.api;

import com.ftpupdater.api.common.request.Requester;
import com.ftpupdater.api.common.request.UploadMode;
import com.ftpupdater.api.file.FileStorageException;
import com.ftpupdater.api.upload.application.port.in.UploadFileUseCase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * "올리기는 FTP 로, 내려받기는 S3 허가증 주소로"를 실제 FTP 서버와 저장소로 확인합니다.
 * 확인하는 것: 기록이 맞게 남는지, FTP 로 올린 파일이 S3 주소로 그대로 받아지는지, 끊긴 올리기가 원래 파일을 망치지 않는지.
 *
 * FTP 접속은 TestFtpProxy 를 거칩니다. 평소에는 그대로 전달하고, "완료 답이 사라짐" 같은 사고를 흉내 낼 수 있습니다.
 *
 * 필요한 것: 도커 ftpupdater-ftp (dev/ftp/docker-compose.yml) 와 brunosong-seaweedfs, application-local.yaml 의 S3 키.
 * 없으면 이 테스트는 건너뜁니다.
 */
@SpringBootTest(properties = {"app.storage.type=s3", "app.ftp.enabled=true",
        "app.ftp.result-check-interval=100ms"})
@ActiveProfiles("test")
@EnabledIf("canRun")
class FtpUploadApiTests {

    private static final int FTP_PORT = 2121;

    private static TestFtpProxy ftpProxy;

    private final HttpClient storageHttp = HttpClient.newHttpClient(); // 앱처럼 저장소에서 바로 받는 용도

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private UploadFileUseCase uploadFileUseCase;

    private MockMvc mvc;
    private String folder; // 테스트마다 다른 폴더

    static boolean canRun() {
        return S3DirectUploadApiTests.hasS3Keys() && isFtpServerRunning();
    }

    private static boolean isFtpServerRunning() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", FTP_PORT), 1000);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) throws IOException {
        ftpProxy = TestFtpProxy.start(FTP_PORT);
        S3DirectUploadApiTests.s3Settings(registry);
        registry.add("app.ftp.host", () -> "127.0.0.1");
        registry.add("app.ftp.port", () -> ftpProxy.port());
        registry.add("app.ftp.username", () -> "ftpupdater_test");
        registry.add("app.ftp.password", () -> "test-ftp-password"); // 내 PC 전용 시험 계정의 가짜 비밀번호
    }

    @AfterAll
    static void stopProxy() throws IOException {
        ftpProxy.stop();
    }

    @BeforeEach
    void setUp() {
        ftpProxy.behave(TestFtpProxy.Behavior.NORMAL);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        TestPermissions.allowEverything(jdbc, "kim", "lee", "hong", "park", "boss");
        folder = "/ftp-" + UUID.randomUUID().toString().substring(0, 8) + "/하위 폴더";
    }

    // ───────── 도우미 ─────────

    private static RequestPostProcessor loggedInAs(String username) {
        return jwt().jwt(token -> token.subject(username).claim("name", username + "님"));
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private void uploadAndExpect(String username, String fileName, byte[] content, String action) throws Exception {
        mvc.perform(put("/api/files").param("mode", "TRANSCODING").with(loggedInAs(username))
                        .param("folderPath", folder).param("fileName", fileName)
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(content))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value(action))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.fileSize").value(content.length));
    }

    /** 앱이 하듯이 허가증 주소를 받아 저장소(S3)에서 바로 내려받습니다. */
    private byte[] downloadDirect(String fileName) throws Exception {
        String body = "{\"folderPath\":\"" + folder + "\",\"fileName\":\"" + fileName + "\"}";
        String response = mvc.perform(post("/api/downloads").with(loggedInAs("hong"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direct").value(true))
                .andReturn().getResponse().getContentAsString();
        String downloadUrl = JsonPath.read(response, "$.downloadUrl");
        HttpResponse<byte[]> downloaded = storageHttp.send(HttpRequest.newBuilder(URI.create(downloadUrl)).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(downloaded.statusCode()).isEqualTo(200);
        return downloaded.body();
    }

    private int uploadRecordCount() {
        return jdbc.queryForObject("select count(*) from file_record where folder_path = ? and action in ('NEW', 'OVERWRITE')",
                Integer.class, folder);
    }

    /** 앞부분만 주고 끊기는 올리기 (사용자의 네트워크가 끊긴 상황) */
    private static InputStream brokenAfter(String firstPart) {
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("사용자 접속이 끊김");
            }
        };
        return new SequenceInputStream(new ByteArrayInputStream(bytes(firstPart)), broken);
    }

    // ───────── 시험 ─────────

    @Test
    void FTP_로_올리고_기록된_파일을_S3_주소로_그대로_받는다() throws Exception {
        // 앱이 "올릴래요"를 물으면 서버로 보내라고 답함
        String startBody = "{\"folderPath\":\"" + folder + "\",\"fileName\":\"영상 1.mp4\",\"fileSize\":4,\"mode\":\"TRANSCODING\"}";
        mvc.perform(post("/api/uploads").with(loggedInAs("kim"))
                        .contentType(MediaType.APPLICATION_JSON).content(startBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.direct").value(false));

        // 줄바꿈(0x0D, 0x0A)이 든 내용도 바뀌지 않아야 함 (바이너리 방식)
        byte[] first = {0, 13, 10, (byte) 255};
        uploadAndExpect("kim", "영상 1.mp4", first, "NEW");
        assertThat(downloadDirect("영상 1.mp4")).isEqualTo(first);

        byte[] second = bytes("바꾼 내용\n두 번째 줄\r\n");
        uploadAndExpect("lee", "영상 1.mp4", second, "OVERWRITE");
        assertThat(downloadDirect("영상 1.mp4")).isEqualTo(second);
        assertThat(uploadRecordCount()).isEqualTo(2);
    }

    @Test
    void 올리다_끊기면_원래_파일과_기록이_그대로다() throws Exception {
        uploadAndExpect("kim", "a.txt", bytes("원래 내용"), "NEW");

        Requester lee = new Requester("lee", "lee님", "127.0.0.1", "test");
        assertThatThrownBy(() -> uploadFileUseCase.upload(lee, UploadMode.TRANSCODING, folder, "a.txt", brokenAfter("잘린")))
                .isInstanceOf(FileStorageException.class);

        assertThat(downloadDirect("a.txt")).isEqualTo(bytes("원래 내용"));
        assertThat(uploadRecordCount()).isEqualTo(1);
    }

    @Test
    void 완료_답을_못_받아도_저장소에_들어갔으면_기록한다() throws Exception {
        uploadAndExpect("kim", "a.txt", bytes("원래 내용"), "NEW");
        ftpProxy.behave(TestFtpProxy.Behavior.LOSE_DONE_REPLY);

        uploadAndExpect("lee", "a.txt", bytes("바꾼 내용"), "OVERWRITE");

        assertThat(downloadDirect("a.txt")).isEqualTo(bytes("바꾼 내용"));
        assertThat(uploadRecordCount()).isEqualTo(2);
    }

    @Test
    void 들어가지_않았으면_원래_파일의_크기가_같아도_기록하지_않는다() throws Exception {
        uploadAndExpect("kim", "a.txt", bytes("원래 내용"), "NEW");
        ftpProxy.behave(TestFtpProxy.Behavior.REFUSE_UPLOAD);

        // "원래 내용"과 "바꾼 내용"은 크기가 같음
        mvc.perform(put("/api/files").param("mode", "TRANSCODING").with(loggedInAs("lee"))
                        .param("folderPath", folder).param("fileName", "a.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("바꾼 내용")))
                .andExpect(status().isBadGateway());

        assertThat(downloadDirect("a.txt")).isEqualTo(bytes("원래 내용"));
        assertThat(uploadRecordCount()).isEqualTo(1);
    }

    @Test
    void 이름에_줄바꿈을_넣어_FTP_명령을_끼워_넣을_수_없다() throws Exception {
        uploadAndExpect("kim", "a.txt", bytes("원래 내용"), "NEW");

        mvc.perform(put("/api/files").param("mode", "TRANSCODING").with(loggedInAs("lee"))
                        .param("folderPath", folder).param("fileName", "b.txt\r\nDELE a.txt")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("내용")))
                .andExpect(status().is5xxServerError());

        assertThat(downloadDirect("a.txt")).isEqualTo(bytes("원래 내용"));
        assertThat(uploadRecordCount()).isEqualTo(1);
    }

    @Test
    void 같은_서버에서_고른_접속으로_올라가고_어느_접속인지_기록한다() throws Exception {
        mvc.perform(get("/api/upload-modes").with(loggedInAs("kim")))
                .andExpect(status().isOk())
                .andExpect(content().json("[\"NORMAL\",\"TRANSCODING\"]"));

        // 일반: 저장소로 바로 보내라고 답함
        startUpload("kim", "NORMAL").andExpect(status().isOk()).andExpect(jsonPath("$.direct").value(true));

        // 트랜스코딩: 서버를 거쳐 FTP 로
        uploadAndExpect("kim", "a.mp4", bytes("영상"), "NEW");
        assertThat(jdbc.queryForObject("select upload_mode from file_record where folder_path = ?", String.class, folder))
                .isEqualTo("TRANSCODING");
    }

    @Test
    void 일반_접속만_허용된_사람은_트랜스코딩으로_올리지_못한다() throws Exception {
        TestPermissions.allow(jdbc, "normalonly", folder, true, false);
        TestPermissions.allowUploadModes(jdbc, "normalonly", true, false);

        mvc.perform(get("/api/upload-modes").with(loggedInAs("normalonly")))
                .andExpect(content().json("[\"NORMAL\"]"));
        startUpload("normalonly", "TRANSCODING").andExpect(status().isForbidden());
        mvc.perform(put("/api/files").param("mode", "TRANSCODING").with(loggedInAs("normalonly"))
                        .param("folderPath", folder).param("fileName", "a.mp4")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(bytes("영상")))
                .andExpect(status().isForbidden());
        assertThat(uploadRecordCount()).isZero();
        startUpload("normalonly", "NORMAL").andExpect(status().isOk());
    }

    private ResultActions startUpload(String username, String mode) throws Exception {
        String body = "{\"folderPath\":\"" + folder + "\",\"fileName\":\"a.mp4\",\"fileSize\":4,\"mode\":\"" + mode + "\"}";
        return mvc.perform(post("/api/uploads").with(loggedInAs(username))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
