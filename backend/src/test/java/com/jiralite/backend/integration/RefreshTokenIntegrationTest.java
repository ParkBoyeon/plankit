package com.jiralite.backend.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Refresh Token — 회전 / 재사용 탐지 / 로그아웃")
class RefreshTokenIntegrationTest extends IntegrationTestSupport {

    private MvcResult refresh(String cookie) throws Exception {
        var request = post("/api/auth/refresh");
        if (cookie != null) {
            request = request.cookie(refreshCookie(cookie));
        }
        return mvc.perform(request).andReturn();
    }

    private MvcResult logout(String cookie) throws Exception {
        var request = post("/api/auth/logout");
        if (cookie != null) {
            request = request.cookie(refreshCookie(cookie));
        }
        return mvc.perform(request).andReturn();
    }

    @Test
    @DisplayName("refresh 는 새 Access Token 과 새 쿠키를 주고, 새 쿠키로 다시 갱신할 수 있다")
    void refresh_rotates() throws Exception {
        TestUser user = newUser();

        MvcResult first = refresh(user.refreshToken());
        assertThat(first.getResponse().getStatus()).isEqualTo(200);
        assertThat(body(first).at("/data/accessToken").asText()).isNotEmpty();
        String r2 = refreshCookieValue(first);
        assertThat(r2).isNotEqualTo(user.refreshToken());

        assertThat(refresh(r2).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("쿠키 없이 refresh 하면 401 INVALID_REFRESH_TOKEN")
    void refresh_withoutCookie_401() throws Exception {
        mvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    @DisplayName("회전된 옛 쿠키를 다시 쓰면 401 이고, 같은 family 의 현재 쿠키도 함께 무효화된다")
    void reuse_revokesWholeFamily() throws Exception {
        TestUser user = newUser();
        String r1 = user.refreshToken();
        String r2 = refreshCookieValue(refresh(r1));

        assertThat(refresh(r1).getResponse().getStatus()).isEqualTo(401);
        assertThat(refresh(r2).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("재사용 탐지는 다른 로그인(family)에 영향을 주지 않는다")
    void reuse_doesNotAffectOtherFamily() throws Exception {
        TestUser device1 = newUser();
        TestUser device2 = login(device1.loginId());

        String r1 = device1.refreshToken();
        refresh(r1);
        refresh(r1); // 탐지 → device1 family 무효화

        assertThat(refresh(device2.refreshToken()).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("로그아웃은 삭제 쿠키(Max-Age=0)를 내리고, 미리 복사해 둔 쿠키도 서버에서 무효화된다")
    void logout_revokesOnServer() throws Exception {
        TestUser user = newUser();
        String copied = user.refreshToken();

        MvcResult result = logout(copied);
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(setCookieHeader(result)).contains("Max-Age=0").contains("Path=/api/auth");

        assertThat(refresh(copied).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("회전 후 옛 쿠키로 로그아웃해도 현재 쿠키까지 family 단위로 무효화된다")
    void logout_withOldCookie_revokesCurrent() throws Exception {
        TestUser user = newUser();
        String r1 = user.refreshToken();
        String r2 = refreshCookieValue(refresh(r1));

        assertThat(logout(r1).getResponse().getStatus()).isEqualTo(200);
        assertThat(refresh(r2).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("로그아웃은 멱등하다 — 쿠키 없음 / 엉터리 쿠키 / 두 번째 호출 모두 200 + 삭제 쿠키")
    void logout_isIdempotent() throws Exception {
        TestUser user = newUser();

        for (String cookie : new String[]{null, "garbage", user.refreshToken(), user.refreshToken()}) {
            MvcResult result = logout(cookie);
            assertThat(result.getResponse().getStatus()).isEqualTo(200);
            assertThat(setCookieHeader(result)).contains("Max-Age=0");
        }
    }

    @Test
    @DisplayName("로그아웃은 permitAll — 엉터리 Access Token 이 헤더에 있어도 거절되지 않는다")
    void logout_ignoresInvalidAccessToken() throws Exception {
        mvc.perform(post("/api/auth/logout").header(HttpHeaders.AUTHORIZATION, "Bearer garbage"))
                .andExpect(status().isOk());
    }
}
