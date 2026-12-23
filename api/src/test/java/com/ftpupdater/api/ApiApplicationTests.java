package com.ftpupdater.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 서버 전체를 띄워서 로그인 API가 제대로 동작하는지 확인합니다.
 * (test 프로필: 메모리 DB + 테스트용 가짜 비밀키, 관리자 비밀번호는 test-password)
 */
@SpringBootTest
@ActiveProfiles("test")
class ApiApplicationTests {

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private JdbcTemplate jdbc;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	@Test
	void 올바른_아이디_비밀번호면_토큰을_받는다() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"admin\",\"password\":\"test-password\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.tokenType").value("Bearer"))
				.andExpect(jsonPath("$.displayName").value("관리자"))
				.andExpect(jsonPath("$.admin").value(true));
	}

	@Test
	void 관리자_토큰으로_관리자_API를_부를_수_있다() throws Exception {
		MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"admin\",\"password\":\"test-password\"}"))
				.andReturn();
		String body = login.getResponse().getContentAsString();
		String token = body.replaceAll(".*\"accessToken\":\"([^\"]+)\".*", "$1");

		mvc.perform(get("/api/admin/records").header("Authorization", "Bearer " + token).param("from", "2026-12-01T00:00:00Z").param("to", "2027-01-01T00:00:00Z"))
				.andExpect(status().isOk());
	}

	@Test
	void 관리자_페이지_주소에서_온_요청은_CORS를_허락한다() throws Exception {
		mvc.perform(options("/api/admin/records")
						.header("Origin", "http://localhost:18091")
						.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:18091"));
	}

	@Test
	void 모르는_주소에서_온_요청은_CORS를_거부한다() throws Exception {
		mvc.perform(options("/api/admin/records")
						.header("Origin", "http://evil.example.com")
						.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isForbidden());
	}

	@Test
	void 비밀번호가_틀리면_401() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("LOGIN_FAILED"));
	}

	@Test
	void 아이디를_비우면_400() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"\",\"password\":\"x\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
	}

	@Test
	void 토큰_없이_내정보를_부르면_401() throws Exception {
		mvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void 받은_토큰으로_내정보를_볼_수_있다() throws Exception {
		MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"admin\",\"password\":\"test-password\"}"))
				.andReturn();
		String body = login.getResponse().getContentAsString();
		String token = body.replaceAll(".*\"accessToken\":\"([^\"]+)\".*", "$1");

		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("admin"))
				.andExpect(jsonPath("$.admin").value(true));
	}

	/** 관리자 서버가 비활성화할 때와 같은 변경을 DB 에 직접 합니다. */
	@Test
	void 비활성화하면_이미_받은_토큰도_바로_막힌다() throws Exception {
		jdbc.update("INSERT INTO app_user (username, password_hash, display_name, enabled, admin, created_at) "
				+ "SELECT 'leaver', password_hash, '퇴사자', true, false, now() FROM app_user WHERE username = 'admin'");
		try {
			String token = logIn("leaver");
			mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk());

			jdbc.update("UPDATE app_user SET enabled = false, login_version = login_version + 1 WHERE username = 'leaver'");
			mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());

			// 다시 활성화해도 예전 토큰은 살아나지 않고, 새로 로그인해야 함
			jdbc.update("UPDATE app_user SET enabled = true WHERE username = 'leaver'");
			mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
			mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + logIn("leaver"))).andExpect(status().isOk());
		} finally {
			jdbc.update("DELETE FROM app_user WHERE username = 'leaver'");
		}
	}

	private String logIn(String username) throws Exception {
		MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"" + username + "\",\"password\":\"test-password\"}"))
				.andExpect(status().isOk())
				.andReturn();
		return login.getResponse().getContentAsString().replaceAll(".*\"accessToken\":\"([^\"]+)\".*", "$1");
	}
}
