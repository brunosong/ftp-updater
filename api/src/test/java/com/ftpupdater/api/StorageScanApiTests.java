package com.ftpupdater.api;

import com.ftpupdater.api.scan.application.port.in.RunStorageScanUseCase;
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 저장소 점검(초기 가져오기, 대사)을 실제 S3 저장소로 확인합니다.
 * 확인하는 것: 목록의 기존 기록을 덮어쓰지 않는가, 기록 없이 생김·사라짐·바뀜을 빠짐없이 찾는가,
 *             대사가 목록을 고치지 않는가, 관리자만 시작하는가, 한 번에 하나만 도는가.
 *
 * 저장소: 도커 ftpupdater-seaweedfs (localhost:8334) 의 점검 테스트 전용 버킷 ftpupdater-scan-test
 *         (버킷 전체를 훑는 기능이라 다른 테스트의 파일과 섞이지 않게 따로 씀. 없으면 만들고, 테스트마다 비움)
 * 키: application-local.yaml 의 app.s3.access-key / secret-key. 없으면 이 테스트는 건너뜁니다.
 *
 * 조각을 일부러 아주 작게(2개 × 1쪽) 해서, 여러 조각에 걸쳐 "이어서 하기"가 맞게 되는지도 함께 봅니다.
 */
@SpringBootTest(properties = {
        "app.storage.type=s3",
        "app.storage-scan.page-size=2",
        "app.storage-scan.pages-per-slice=1",
        // 테스트에서 방금 넣은 파일도 보게: "이 시각 이후에 바뀐 것은 건너뜀" 의 기준을 1시간 뒤로
        // (도커 저장소의 시계가 이 PC 보다 조금 빨라도 건너뛰지 않게 넉넉히)
        "app.storage-scan.recent-change-grace=-1h"
})
@ActiveProfiles("test")
@EnabledIf("hasS3Keys")
class StorageScanApiTests {

    private static final Path LOCAL_SETTINGS = Path.of("src/main/resources/application-local.yaml");
    private static final String BUCKET = "ftpupdater-scan-test";

    /**
     * 폴더 경로가 550자인 파일. 저장소(키 1,024바이트까지)에는 들어가지만 목록의 폴더 칸(500자)에는 안 들어감.
     * (SeaweedFS 는 \ 를 / 로 바꿔 저장하고 이름 한 칸을 255바이트로 막아서, 이 모양으로 시험함)
     */
    private static final String TOO_LONG_NAME = "abcdefghi/".repeat(55) + "x.txt";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private S3Client s3Client;

    @Autowired
    private RunStorageScanUseCase runStorageScanUseCase;

    private MockMvc mvc;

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
        registry.add("app.s3.bucket", () -> BUCKET);
        registry.add("app.s3.access-key", () -> local.getProperty("app.s3.access-key"));
        registry.add("app.s3.secret-key", () -> local.getProperty("app.s3.secret-key"));
    }

    /** 저장소 버킷과 목록·점검 표를 비웁니다. (기록 표는 그대로: 점검이 기록을 남기지 않는지 세려고 개수만 봄) */
    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        TestPermissions.allowEverything(jdbc, "kim", "lee", "hong", "park", "boss");
        createBucketIfMissing();
        emptyBucket();
        jdbc.update("delete from storage_mismatch");
        jdbc.update("delete from storage_scan");
        jdbc.update("delete from stored_file");
        jdbc.update("delete from stored_folder");
    }

    // ───────── 시험 ─────────

    @Test
    void 초기_가져오기는_저장소에만_있던_파일을_넣고_이미_있던_목록은_덮어쓰지_않는다() throws Exception {
        putToStorage("files/맨위.txt", "12345");
        putToStorage("files/배포/2026/설치.zip", "abc");
        putToStorage("files/배포/설명.txt", "바뀐 내용");      // 목록에는 kim 이 올린 다른 크기로 있음
        putToStorage("files/빈폴더/", "");                    // 사이버덕이 만드는 빈 폴더 표시 (파일 아님)
        putToStorage("files/" + TOO_LONG_NAME, "x");          // 목록 칸(500자)에 들어가지 않는 경로
        putToStorage("incoming/올리는중", "x");                // 받는 자리는 보지 않음
        listFile("/배포", "설명.txt", 99, "kim");
        int recordsBefore = countRecords();

        long scanId = startScan("IMPORT", asAdmin("boss"));
        runUntilFinished(scanId);

        // 저장소에만 있던 파일: 올린 사람 없이(기록 없음) 들어감. 위 폴더도 함께
        assertThat(uploaderOf("/", "맨위.txt")).isEqualTo("(없음)");
        assertThat(uploaderOf("/배포/2026", "설치.zip")).isEqualTo("(없음)");
        assertThat(folderCount("/배포")).isEqualTo(1);
        assertThat(folderCount("/배포/2026")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select file_count from stored_folder where path = '/배포/2026'", Long.class)).isEqualTo(1L);
        // 이미 있던 줄: 크기가 달라도 고치지 않음 (kim 이 올렸다는 사실이 지워지면 안 됨) → 알림만
        assertThat(uploaderOf("/배포", "설명.txt")).isEqualTo("kim");
        assertThat(jdbc.queryForObject("select file_size from stored_file where file_name = '설명.txt'", Long.class))
                .isEqualTo(99L);
        // 빈 폴더 표시, 받는 자리, 이상한 이름은 목록에 들어가지 않음
        assertThat(jdbc.queryForObject("select count(*) from stored_file", Integer.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("select count(*) from stored_file where folder_path like '%빈폴더%' or file_name = '올리는중'",
                Integer.class)).isZero();

        // 파일마다 기록을 남기지 않고, 작업 줄 하나가 기록: 누가 · 몇 개
        assertThat(countRecords()).isEqualTo(recordsBefore);
        Map<String, Object> scan = scanRow(scanId);
        assertThat(scan.get("status")).isEqualTo("DONE");
        assertThat(scan.get("started_by")).isEqualTo("boss");
        assertThat(scan.get("imported_count")).isEqualTo(2L);
        assertThat(mismatchKinds(scanId)).containsExactlyInAnyOrder(
                "SIZE_DIFFERENT /배포/설명.txt", "UNSUPPORTED_NAME " + TOO_LONG_NAME);
    }

    @Test
    void 대사는_기록_없이_생기고_사라지고_바뀐_파일을_찾고_목록은_고치지_않는다() throws Exception {
        putToStorage("files/문서/그대로.txt", "same");
        putToStorage("files/문서/몰래넣음.txt", "new");
        putToStorage("files/문서/몰래바꿈.txt", "changed!");
        putToStorage("files/다른폴더/깊이/몰래넣음2.txt", "new");
        listFile("/문서", "그대로.txt", 4, "kim");
        listFile("/문서", "몰래바꿈.txt", 3, "kim");
        listFile("/문서", "몰래지움.txt", 10, "kim");          // 저장소에는 없음
        listFile("/텅빈폴더", "몰래지움2.txt", 10, "lee");      // 저장소에 폴더째 없음
        listFile("/", "맨위지움.txt", 1, "lee");
        int listBefore = jdbc.queryForObject("select count(*) from stored_file", Integer.class);

        long scanId = startScan("RECONCILE", asAdmin("boss"));
        runUntilFinished(scanId);

        assertThat(mismatchKinds(scanId)).containsExactlyInAnyOrder(
                "NOT_IN_LIST /문서/몰래넣음.txt",
                "NOT_IN_LIST /다른폴더/깊이/몰래넣음2.txt",
                "SIZE_DIFFERENT /문서/몰래바꿈.txt",
                "NOT_IN_STORAGE /문서/몰래지움.txt",
                "NOT_IN_STORAGE /텅빈폴더/몰래지움2.txt",
                "NOT_IN_STORAGE /맨위지움.txt");
        // 알리기만: 목록은 그대로
        assertThat(jdbc.queryForObject("select count(*) from stored_file", Integer.class)).isEqualTo(listBefore);
        assertThat(jdbc.queryForObject("select file_size from stored_file where file_name = '몰래바꿈.txt'", Long.class))
                .isEqualTo(3L);
        assertThat(scanRow(scanId).get("mismatch_count")).isEqualTo(6L);
    }

    @Test
    void 관리자만_시작할_수_있고_끝나지_않은_점검이_있으면_또_시작할_수_없다() throws Exception {
        mvc.perform(post("/api/admin/storage-scans").with(jwt().jwt(token -> token.subject("kim")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"kind\":\"IMPORT\"}"))
                .andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("select count(*) from storage_scan", Integer.class)).isZero();

        startScan("RECONCILE", asAdmin("boss"));
        mvc.perform(post("/api/admin/storage-scans").with(asAdmin("boss2"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"kind\":\"IMPORT\"}"))
                .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select count(*) from storage_scan", Integer.class)).isEqualTo(1);
    }

    @Test
    void 폴더_불러오기는_그_폴더_바로_안만_보이게_하고_다른_곳은_건드리지_않는다() throws Exception {
        putToStorage("files/배포/a.txt", "1");
        putToStorage("files/배포/a/안쪽.txt", "1");        // 하위 폴더 a: 이름순으로 파일 사이에 끼어 옴
        putToStorage("files/배포/b.txt", "22");
        putToStorage("files/배포/c.txt", "333");
        putToStorage("files/배포/하위/깊은.txt", "1");
        putToStorage("files/배포/빈하위/", "");             // 사이버덕이 만든 빈 폴더
        putToStorage("files/다른폴더/x.txt", "1");
        listFile("/배포", "b.txt", 22, "kim");              // 이미 보이는 파일

        // 관리자가 아닌 사람도 데스크톱 프로그램에서 부를 수 있음. 조각이 작아(2개) 첫 조각에 다 못 끝냄
        String response = mvc.perform(post("/api/folders/import").with(jwt().jwt(token -> token.subject("lee")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"folderPath\":\"/배포\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long scanId = ((Number) JsonPath.read(response, "$.id")).longValue();
        runUntilFinished(scanId);

        // 그 폴더 바로 안의 파일만 새로 보임. 이미 있던 줄은 그대로
        assertThat(uploaderOf("/배포", "a.txt")).isEqualTo("(없음)");
        assertThat(uploaderOf("/배포", "c.txt")).isEqualTo("(없음)");
        assertThat(uploaderOf("/배포", "b.txt")).isEqualTo("kim");
        // 하위 폴더는 이름만 보임 (들어가서 다시 누르면 그 안의 파일이 보임)
        assertThat(folderCount("/배포/a")).isEqualTo(1);
        assertThat(folderCount("/배포/하위")).isEqualTo(1);
        assertThat(folderCount("/배포/빈하위")).isEqualTo(1);
        // 하위 폴더 안과 다른 폴더는 건드리지 않음
        assertThat(jdbc.queryForObject("select count(*) from stored_file", Integer.class)).isEqualTo(3);
        assertThat(folderCount("/다른폴더")).isZero();

        Map<String, Object> scan = scanRow(scanId);
        assertThat(scan.get("status")).isEqualTo("DONE");
        assertThat(scan.get("started_by")).isEqualTo("lee");
        assertThat(scan.get("folder_path")).isEqualTo("/배포");
        assertThat(scan.get("imported_count")).isEqualTo(2L);
    }

    @Test
    void 전체_점검이_도는_중에도_폴더는_불러올_수_있고_같은_폴더는_하나만_돈다() throws Exception {
        putToStorage("files/배포/a.txt", "1");
        putToStorage("files/배포/b.txt", "1");
        putToStorage("files/배포/c.txt", "1");               // 조각(2개)보다 많아서 첫 조각에 안 끝남
        startScan("RECONCILE", asAdmin("boss"));            // 저장소 전체 (아직 진행 전)

        mvc.perform(post("/api/folders/import").with(jwt().jwt(token -> token.subject("lee")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"folderPath\":\"/배포\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/folders/import").with(jwt().jwt(token -> token.subject("kim")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"folderPath\":\"/배포\"}"))
                .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select count(*) from storage_scan", Integer.class)).isEqualTo(2);
    }

    // ───────── 도우미 ─────────

    private static RequestPostProcessor asAdmin(String username) {
        return jwt().jwt(token -> token.subject(username)).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private long startScan(String kind, RequestPostProcessor who) throws Exception {
        String response = mvc.perform(post("/api/admin/storage-scans").with(who)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"kind\":\"" + kind + "\"}"))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    /** 스케줄러 대신 조각을 직접 돌립니다. (조각이 작아서 여러 번) */
    private void runUntilFinished(long scanId) {
        for (int slice = 0; slice < 200; slice++) {
            runStorageScanUseCase.runNextSlice();
            String status = (String) scanRow(scanId).get("status");
            if (!status.equals("WAITING") && !status.equals("RUNNING")) {
                return;
            }
        }
        throw new AssertionError("저장소 점검이 200 조각 안에 끝나지 않았습니다.");
    }

    private Map<String, Object> scanRow(long scanId) {
        return jdbc.queryForMap("select * from storage_scan where id = ?", scanId);
    }

    /** "종류 경로" 모양으로. 예) "NOT_IN_LIST /문서/몰래넣음.txt" */
    private List<String> mismatchKinds(long scanId) {
        return jdbc.queryForList("""
                select kind || ' ' || case
                    when folder_path is null then file_name
                    when folder_path = '/' then '/' || file_name
                    else folder_path || '/' || file_name end
                from storage_mismatch where scan_id = ?
                """, String.class, scanId);
    }

    /** 목록에 직접 한 줄 (이 프로그램으로 예전에 올렸던 파일). 시각은 오래전 */
    private void listFile(String folderPath, String fileName, long fileSize, String uploadedBy) {
        jdbc.update("insert into stored_file (folder_path, file_name, file_size, modified_at, uploaded_by) "
                + "values (?, ?, ?, timestamptz '2020-01-01 00:00:00Z', ?)", folderPath, fileName, fileSize, uploadedBy);
        if (!folderPath.equals("/")) {
            jdbc.update("insert into stored_folder (path, parent_path) values (?, '/') on conflict do nothing", folderPath);
        }
    }

    private String uploaderOf(String folderPath, String fileName) {
        List<String> uploaders = jdbc.query(
                "select coalesce(uploaded_by, '(없음)') from stored_file where folder_path = ? and file_name = ?",
                (row, index) -> row.getString(1), folderPath, fileName);
        assertThat(uploaders).as("목록에 있어야 함: " + folderPath + " " + fileName).hasSize(1);
        return uploaders.get(0);
    }

    private int folderCount(String path) {
        return jdbc.queryForObject("select count(*) from stored_folder where path = ?", Integer.class, path);
    }

    private int countRecords() {
        return jdbc.queryForObject("select count(*) from file_record", Integer.class);
    }

    /** 사이버덕처럼 이 프로그램을 거치지 않고 저장소에 바로 넣기 */
    private void putToStorage(String key, String content) {
        s3Client.putObject(builder -> builder.bucket(BUCKET).key(key),
                RequestBody.fromBytes(content.getBytes(StandardCharsets.UTF_8)));
    }

    private void createBucketIfMissing() {
        try {
            s3Client.headBucket(builder -> builder.bucket(BUCKET));
        } catch (NoSuchBucketException e) {
            s3Client.createBucket(builder -> builder.bucket(BUCKET));
        }
    }

    private void emptyBucket() {
        for (ListObjectsV2Response page : s3Client.listObjectsV2Paginator(builder -> builder.bucket(BUCKET))) {
            for (S3Object object : page.contents()) {
                s3Client.deleteObject(builder -> builder.bucket(BUCKET).key(object.key()));
            }
        }
    }
}
