package com.ftpupdater.api;

import com.ftpupdater.api.upload.application.port.in.SettleFtpUploadsUseCase;
import com.jayway.jsonpath.JsonPath;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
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
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * "앱이 업체 FTP 로 직접 올리기"를 실제 FTP 서버와 저장소로 확인합니다. 이 테스트가 앱 대신 FTP 로 올립니다.
 * 확인하는 것: 기록이 빠지거나 틀리거나 두 번 남지 않는지, 접속 정보가 권한 있는 사람에게만 나가는지.
 *
 * 필요한 것은 FtpUploadApiTests 와 같습니다. 없으면 건너뜁니다.
 */
@SpringBootTest(properties = {"app.storage.type=s3", "app.ftp.enabled=true", "app.ftp.direct-from-client=true",
        "app.ftp.result-check-interval=100ms"})
@ActiveProfiles("test")
@EnabledIf("com.ftpupdater.api.FtpUploadApiTests#canRun")
class FtpDirectUploadApiTests {

    private static final String FTP_USERNAME = "ftpupdater_test";
    private static final String FTP_PASSWORD = "test-ftp-password"; // 내 PC 전용 시험 계정의 가짜 비밀번호

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SettleFtpUploadsUseCase settleFtpUploadsUseCase;

    private MockMvc mvc;
    private String folder; // 테스트마다 다른 폴더

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) {
        S3DirectUploadApiTests.s3Settings(registry);
        registry.add("app.ftp.host", () -> "127.0.0.1");
        registry.add("app.ftp.port", () -> 2121);
        registry.add("app.ftp.username", () -> FTP_USERNAME);
        registry.add("app.ftp.password", () -> FTP_PASSWORD);
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        TestPermissions.allowEverything(jdbc, "kim", "lee");
        jdbc.update("DELETE FROM pending_ftp_upload"); // 다른 테스트가 남긴 요청
        folder = "/ftp-direct-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // ───────── 도우미 ─────────

    private static RequestPostProcessor loggedInAs(String username) {
        return jwt().jwt(token -> token.subject(username).claim("name", username + "님"));
    }

    private ResultActions start(String username, long fileSize) throws Exception {
        String body = "{\"folderPath\":\"" + folder + "\",\"fileName\":\"영상.mp4\",\"fileSize\":" + fileSize + "}";
        return mvc.perform(post("/api/ftp-uploads").with(loggedInAs(username))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String startAndGetId(String username, long fileSize) throws Exception {
        String response = start(username, fileSize).andExpect(status().isOk())
                .andExpect(jsonPath("$.ftpFolder").value(folder))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.uploadId");
    }

    private ResultActions complete(String username, String uploadId) throws Exception {
        return mvc.perform(post("/api/ftp-uploads/" + uploadId + "/complete").with(loggedInAs(username)));
    }

    /** 앱이 하듯이 FTP 서버로 직접 올립니다. */
    private void sendByFtp(String content) throws Exception {
        FTPClient ftp = new FTPClient();
        ftp.setControlEncoding("UTF-8");
        ftp.connect("127.0.0.1", 2121);
        assertThat(ftp.login(FTP_USERNAME, FTP_PASSWORD)).isTrue();
        ftp.enterLocalPassiveMode();
        ftp.setFileType(FTP.BINARY_FILE_TYPE);
        ftp.makeDirectory(folder);
        assertThat(ftp.storeFile(folder + "/영상.mp4", new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)))).isTrue();
        ftp.disconnect();
    }

    /** 이 폴더에 남은 올리기 기록. 예: ["kim NEW", "lee OVERWRITE"] */
    private List<String> uploadRecords() {
        return jdbc.queryForList("select username || ' ' || action from file_record "
                + "where folder_path = ? and upload_mode = 'TRANSCODING' order by id", String.class, folder);
    }

    /** 방금 들어온 파일은 앱에 맡기고 건드리지 않으므로, 한 시간 뒤에 도는 것처럼 부릅니다. */
    private int settleOneHourLater() {
        return settleFtpUploadsUseCase.settle(Instant.now().plus(Duration.ofHours(1)));
    }

    // ───────── 시험 ─────────

    @Test
    void 앱이_FTP_로_올리고_완료를_알리면_기록한다() throws Exception {
        String first = startAndGetId("kim", 5);
        sendByFtp("first");
        complete("kim", first).andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("NEW")).andExpect(jsonPath("$.username").value("kim"));

        String second = startAndGetId("lee", 5); // 크기가 같아도 바뀐 것을 알아야 함
        sendByFtp("other");
        complete("lee", second).andExpect(status().isOk()).andExpect(jsonPath("$.action").value("OVERWRITE"));

        assertThat(uploadRecords()).containsExactly("kim NEW", "lee OVERWRITE");
    }

    @Test
    void 올리지_않았거나_덜_올렸으면_완료를_알려도_기록하지_않는다() throws Exception {
        String original = startAndGetId("kim", 5);
        sendByFtp("first");
        complete("kim", original).andExpect(status().isOk());

        String notSent = startAndGetId("lee", 5); // 원래 파일과 크기가 같지만 올리지 않음
        complete("lee", notSent).andExpect(status().isConflict());

        String cut = startAndGetId("lee", 10);
        sendByFtp("cut");
        complete("lee", cut).andExpect(status().isConflict());

        settleOneHourLater();
        assertThat(uploadRecords()).containsExactly("kim NEW");
    }

    @Test
    void 완료를_알리지_못해도_서버가_찾아서_한_번만_기록한다() throws Exception {
        String uploadId = startAndGetId("kim", 5);
        sendByFtp("first");

        assertThat(settleFtpUploadsUseCase.settle(Instant.now())).isZero(); // 방금 들어온 것은 앱에 맡김
        settleOneHourLater();
        settleOneHourLater();

        assertThat(uploadRecords()).containsExactly("kim NEW");
        complete("kim", uploadId).andExpect(status().isNotFound());
        assertThat(uploadRecords()).hasSize(1);
    }

    @Test
    void 실패한_뒤_다시_올려도_앞의_요청_때문에_기록이_두_번_남지_않는다() throws Exception {
        startAndGetId("lee", 5);                    // 올리지 못하고 남은 요청 (같은 파일, 같은 크기)
        startAndGetId("kim", 5);                    // kim 의 첫 시도도 실패
        String retry = startAndGetId("kim", 5);
        sendByFtp("first");
        complete("kim", retry).andExpect(status().isOk());

        settleOneHourLater();

        assertThat(uploadRecords()).containsExactly("kim NEW");
    }

    @Test
    void 접속_정보와_올리기는_권한_있는_사람만_완료는_시작한_사람만() throws Exception {
        TestPermissions.allow(jdbc, "normalonly", "/", true, false);
        TestPermissions.allowUploadModes(jdbc, "normalonly", true, false);

        mvc.perform(get("/api/ftp-connection")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/ftp-connection").with(loggedInAs("normalonly"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false)).andExpect(jsonPath("$.password").doesNotExist());
        start("normalonly", 5).andExpect(status().isForbidden());

        mvc.perform(get("/api/ftp-connection").with(loggedInAs("kim"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true)).andExpect(jsonPath("$.password").value(FTP_PASSWORD));

        String uploadId = startAndGetId("kim", 5);
        sendByFtp("first");
        complete("lee", uploadId).andExpect(status().isForbidden());
        assertThat(uploadRecords()).isEmpty();
    }
}
