package com.jiralite.backend.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("인증 / 인가")
class AuthIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("로그인하면 Access Token 은 body 로, Refresh Token 은 HttpOnly 쿠키(Path=/api/auth)로 내려간다")
    void login_issuesAccessTokenAndRefreshCookie() throws Exception {
        String loginId = unique("u");
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("loginId", loginId, "password", PASSWORD, "name", "n"))))
                .andExpect(status().isCreated());

        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("loginId", loginId, "password", PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        assertThat(body(result).toString()).doesNotContain("refreshToken");
        assertThat(setCookieHeader(result))
                .contains("Path=/api/auth")
                .contains("HttpOnly")
                .contains("SameSite=Lax")
                .contains("Max-Age=1209600");
    }

    @Test
    @DisplayName("비밀번호가 틀리면 401 INVALID_CREDENTIALS 이고 쿠키가 내려가지 않는다")
    void wrongPassword_401() throws Exception {
        TestUser user = newUser();

        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("loginId", user.loginId(), "password", "wrong-password"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"))
                .andReturn();

        assertThat(setCookieHeader(result)).isNull();
    }

    @Test
    @DisplayName("토큰이 없거나 위조되면 보호된 API 는 401")
    void missingOrForgedToken_401() throws Exception {
        mvc.perform(get("/api/projects")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/projects").header(HttpHeaders.AUTHORIZATION, "Bearer garbage"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/users/me 는 토큰 사용자의 정보를 주고, 비밀번호는 담지 않는다. 토큰 없으면 401")
    void me() throws Exception {
        TestUser user = newUser();

        MvcResult result = send(user, get("/api/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(user.id()))
                .andExpect(jsonPath("$.data.loginId").value(user.loginId()))
                .andExpect(jsonPath("$.data.role").value("USER"))
                .andReturn();
        assertThat(result.getResponse().getContentAsString()).doesNotContain("password");

        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", user.id());
        send(user, get("/api/users/me")).andExpect(jsonPath("$.data.role").value("ADMIN"));

        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("USER 는 관리자 API 에서 403, ADMIN 은 200 — 승격이 재로그인 없이 즉시 반영된다")
    void adminApi_roleCheck() throws Exception {
        TestUser user = newUser();
        send(user, get("/api/admin/users")).andExpect(status().isForbidden());

        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", user.id());
        send(user, get("/api/admin/users")).andExpect(status().isOk());
    }
}
