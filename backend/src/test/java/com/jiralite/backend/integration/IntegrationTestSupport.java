package com.jiralite.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiralite.backend.TestcontainersConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration Test 공통 기반.
 *
 * - Security 필터 체인 / JWT 필터 / GlobalExceptionHandler / MyBatis / Flyway 를 모두 실제로 태운다(MockMvc).
 * - 인증은 실제 회원가입 → 로그인으로 받은 Access Token 을 쓴다. 테스트용 우회 인증을 두지 않는다.
 * - 격리: 테스트마다 데이터를 지우지 않고, 사용자 / 프로젝트 이름을 매번 고유하게 만든다.
 *   HTTP 레벨 테스트에서 @Transactional 롤백은 요청 처리 트랜잭션에 적용되지 않아 격리 수단이 되지 못한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public abstract class IntegrationTestSupport {

    protected static final String PASSWORD = "password123";
    protected static final String REFRESH_COOKIE = "refreshToken";
    private static final AtomicLong SEQ = new AtomicLong(System.nanoTime() % 1_000_000);

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper om;
    @Autowired
    protected JdbcTemplate jdbc;

    protected record TestUser(long id, String loginId, String accessToken, String refreshToken) {}

    protected String unique(String prefix) {
        return prefix + SEQ.incrementAndGet();
    }

    // ---------- 사용자 ----------

    protected TestUser newUser() throws Exception {
        String loginId = unique("u");
        mvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("loginId", loginId, "password", PASSWORD, "name", loginId))))
                .andExpect(status().isCreated());
        return login(loginId);
    }

    // role 은 토큰에 넣지 않고 매 요청 DB 에서 읽는다. 승격 후 재로그인 없이 같은 토큰이 ADMIN 으로 동작해야 한다.
    protected TestUser newAdmin() throws Exception {
        TestUser user = newUser();
        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", user.id());
        return user;
    }

    protected TestUser login(String loginId) throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("loginId", loginId, "password", PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();
        String accessToken = body(result).at("/data/accessToken").asText();
        Long id = jdbc.queryForObject("SELECT id FROM users WHERE login_id = ?", Long.class, loginId);
        return new TestUser(id, loginId, accessToken, refreshCookieValue(result));
    }

    // ---------- 리소스 ----------

    protected long createProject(TestUser owner) throws Exception {
        String name = unique("P");
        send(owner, post("/api/projects"), Map.of("name", name, "status", "READY"))
                .andExpect(status().isOk());
        return jdbc.queryForObject("SELECT id FROM projects WHERE name = ?", Long.class, name);
    }

    protected long createTask(TestUser user, long projectId, Map<String, Object> fields) throws Exception {
        String title = (String) fields.getOrDefault("title", unique("T"));
        Map<String, Object> body = taskBody(projectId, title, fields);
        send(user, post("/api/tasks"), body).andExpect(status().isOk());
        return jdbc.queryForObject("SELECT id FROM tasks WHERE title = ?", Long.class, title);
    }

    protected Map<String, Object> taskBody(long projectId, String title, Map<String, Object> fields) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", "TODO");
        body.put("priority", "MEDIUM");
        body.putAll(fields);
        body.put("projectId", projectId);
        body.put("title", title);
        return body;
    }

    protected void addMember(TestUser owner, long projectId, TestUser member) throws Exception {
        send(owner, post("/api/projects/{id}/members", projectId), Map.of("loginId", member.loginId()))
                .andExpect(status().isOk());
    }

    // ---------- 요청 ----------

    protected ResultActions send(TestUser user, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(authorize(user, request));
    }

    protected ResultActions send(TestUser user, MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(authorize(user, request)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(body)));
    }

    private MockHttpServletRequestBuilder authorize(TestUser user, MockHttpServletRequestBuilder request) {
        return user == null ? request : request.header(HttpHeaders.AUTHORIZATION, "Bearer " + user.accessToken());
    }

    protected Cookie refreshCookie(String value) {
        return new Cookie(REFRESH_COOKIE, value);
    }

    // ---------- 응답 ----------

    protected JsonNode body(MvcResult result) throws Exception {
        return om.readTree(result.getResponse().getContentAsString());
    }

    protected JsonNode data(ResultActions actions) throws Exception {
        return body(actions.andReturn()).get("data");
    }

    protected String setCookieHeader(MvcResult result) {
        return result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(h -> h.startsWith(REFRESH_COOKIE + "="))
                .findFirst()
                .orElse(null);
    }

    protected String refreshCookieValue(MvcResult result) {
        String header = setCookieHeader(result);
        if (header == null) {
            return null;
        }
        String pair = header.split(";", 2)[0];
        return pair.substring(pair.indexOf('=') + 1);
    }

    protected String json(Object value) throws Exception {
        return om.writeValueAsString(value);
    }
}
