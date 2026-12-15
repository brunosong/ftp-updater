package com.ftpupdater.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 서버 전체를 띄워서 업로드 기록 API가 제대로 동작하는지 확인합니다.
 *
 * 로그인 대신 jwt() 로 "이 사람이 로그인했다"고 흉내 냅니다.
 * 테스트끼리 기록이 섞이지 않게, 테스트마다 다른 폴더(/test-무작위)를 씁니다.
 */
@SpringBootTest
@ActiveProfiles("test")
class UploadRecordApiTests {

    private static final String HASH = "0123456789abcdef".repeat(4); // SHA-256 모양 (64자리)

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;
    private String folder;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        folder = "/test-" + UUID.randomUUID().toString().substring(0, 8);
    }

    // ───────── 도우미 ─────────

    /** 이 사람으로 로그인한 것처럼 요청에 토큰을 붙입니다. */
    private static RequestPostProcessor loggedInAs(String username, String displayName) {
        return jwt().jwt(token -> token.subject(username).claim("name", displayName));
    }

    private String startBody(String fileName) {
        return """
                {"fileName":"%s","fileSize":2048,"fileHash":"%s","folderPath":"%s"}
                """.formatted(fileName, HASH, folder);
    }

    /** 업로드를 시작하고 기록 번호를 돌려줍니다. */
    private long startUpload(String username, String fileName) throws Exception {
        String response = mvc.perform(post("/api/uploads").with(loggedInAs(username, username + "님"))
                        .contentType(MediaType.APPLICATION_JSON).content(startBody(fileName)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        // 응답 {"id":123,...} 에서 id 숫자만 꺼냅니다.
        String id = response.replaceAll(".*\"id\":(\\d+).*", "$1");
        return Long.parseLong(id);
    }

    // ───────── 테스트 ─────────

    @Test
    void 업로드를_시작하면_누가_어디서_올렸는지_서버가_기록한다() throws Exception {
        mvc.perform(post("/api/uploads").with(loggedInAs("hong", "홍길동"))
                        .header("X-Client-Version", "1.2.3")
                        .contentType(MediaType.APPLICATION_JSON).content(startBody("banner.jpg")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.username").value("hong"))
                .andExpect(jsonPath("$.displayName").value("홍길동"))
                .andExpect(jsonPath("$.folderPath").value(folder))
                .andExpect(jsonPath("$.action").value("NEW"))
                .andExpect(jsonPath("$.status").value("UPLOADING"))
                .andExpect(jsonPath("$.clientIp").value("127.0.0.1"))
                .andExpect(jsonPath("$.clientVersion").value("1.2.3"))
                .andExpect(jsonPath("$.startedAt").isNotEmpty());
    }

    @Test
    void 본인이_완료하면_완료로_기록된다() throws Exception {
        long id = startUpload("hong", "a.jpg");

        mvc.perform(post("/api/uploads/" + id + "/complete").with(loggedInAs("hong", "홍길동")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.finishedAt").isNotEmpty());
    }

    @Test
    void 실패를_알리면_이유와_함께_실패로_기록된다() throws Exception {
        long id = startUpload("hong", "a.jpg");

        mvc.perform(post("/api/uploads/" + id + "/fail").with(loggedInAs("hong", "홍길동"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"네트워크 끊김\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"))
                .andExpect(jsonPath("$.failReason").value("네트워크 끊김"));
    }

    @Test
    void 같은_폴더에_같은_이름으로_다시_올리면_덮어씀으로_기록된다() throws Exception {
        long firstId = startUpload("hong", "logo.png");
        mvc.perform(post("/api/uploads/" + firstId + "/complete").with(loggedInAs("hong", "홍길동")))
                .andExpect(status().isOk());

        mvc.perform(post("/api/uploads").with(loggedInAs("kim", "김철수"))
                        .contentType(MediaType.APPLICATION_JSON).content(startBody("logo.png")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.action").value("OVERWRITE"));
    }

    @Test
    void 다른_사람의_기록은_끝낼_수_없다_403() throws Exception {
        long id = startUpload("hong", "a.jpg");

        mvc.perform(post("/api/uploads/" + id + "/complete").with(loggedInAs("kim", "김철수")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_UPLOAD_OWNER"));
    }

    @Test
    void 이미_끝난_기록은_바꿀_수_없다_409() throws Exception {
        long id = startUpload("hong", "a.jpg");
        mvc.perform(post("/api/uploads/" + id + "/complete").with(loggedInAs("hong", "홍길동")))
                .andExpect(status().isOk());

        mvc.perform(post("/api/uploads/" + id + "/complete").with(loggedInAs("hong", "홍길동")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UPLOAD_ALREADY_FINISHED"));
    }

    @Test
    void 없는_기록은_404() throws Exception {
        mvc.perform(post("/api/uploads/99999999/complete").with(loggedInAs("hong", "홍길동")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("UPLOAD_NOT_FOUND"));
    }

    @Test
    void 해시_모양이_틀리면_400() throws Exception {
        String body = """
                {"fileName":"a.jpg","fileSize":1,"fileHash":"not-a-hash","folderPath":"%s"}
                """.formatted(folder);

        mvc.perform(post("/api/uploads").with(loggedInAs("hong", "홍길동"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void 토큰이_없으면_401() throws Exception {
        mvc.perform(post("/api/uploads").contentType(MediaType.APPLICATION_JSON).content(startBody("a.jpg")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 사람과_폴더로_검색하면_최근_것부터_나온다() throws Exception {
        long first = startUpload("hong", "1.jpg");
        long second = startUpload("hong", "2.jpg");
        startUpload("kim", "3.jpg");

        mvc.perform(get("/api/uploads").with(loggedInAs("hong", "홍길동"))
                        .param("username", "hong").param("folderPath", folder))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[1].id").value(first));
    }

    @Test
    void 상위_폴더로_검색하면_하위_폴더_기록도_나온다() throws Exception {
        startUpload("hong", "top.jpg");
        String parentFolder = folder;
        folder = parentFolder + "/sub";
        startUpload("hong", "child.jpg");

        mvc.perform(get("/api/uploads").with(loggedInAs("hong", "홍길동")).param("folderPath", parentFolder))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void beforeId_로_다음_페이지를_가져온다() throws Exception {
        long first = startUpload("hong", "1.jpg");
        startUpload("hong", "2.jpg");
        long third = startUpload("hong", "3.jpg");

        // 첫 페이지 2건: 3번, 2번
        mvc.perform(get("/api/uploads").with(loggedInAs("hong", "홍길동"))
                        .param("folderPath", folder).param("size", "2"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(third));

        // 다음 페이지: 2번보다 작은 것 → 1번
        mvc.perform(get("/api/uploads").with(loggedInAs("hong", "홍길동"))
                        .param("folderPath", folder).param("beforeId", String.valueOf(first + 1)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(first));
    }

    @Test
    void 파일_이름_검색에서_밑줄은_글자_그대로_찾는다() throws Exception {
        startUpload("hong", "a_b.jpg");
        startUpload("hong", "axb.jpg");

        mvc.perform(get("/api/uploads").with(loggedInAs("hong", "홍길동"))
                        .param("folderPath", folder).param("fileName", "A_B"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fileName").value("a_b.jpg"));
    }

    @Test
    void 날짜_모양이_틀리면_400() throws Exception {
        mvc.perform(get("/api/uploads").with(loggedInAs("hong", "홍길동")).param("from", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }
}
