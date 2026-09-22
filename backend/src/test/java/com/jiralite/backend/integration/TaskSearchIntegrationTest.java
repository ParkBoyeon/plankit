package com.jiralite.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 검색 / 필터 / 정렬. 다른 테스트의 데이터와 섞이지 않도록 조회는 항상 이 테스트가 만든 projectId 로 거른다.
 */
@DisplayName("Task 검색 / 필터 / 정렬")
class TaskSearchIntegrationTest extends IntegrationTestSupport {

    private TestUser owner;
    private TestUser member;
    private long project;
    private String login, percent, high, done;   // 제목 → 역할이 드러나게

    @BeforeEach
    void setUp() throws Exception {
        owner = newUser();
        member = newUser();
        project = createProject(owner);
        addMember(owner, project, member);

        login = unique("login-");
        percent = unique("sale-50%_off-");
        high = unique("high-");
        done = unique("done-");

        createTask(owner, project, Map.of("title", login, "description", "LOGIN page broken",
                "priority", "MEDIUM", "dueDate", "2026-10-10", "assigneeId", member.id()));
        createTask(owner, project, Map.of("title", percent, "priority", "LOW"));
        createTask(owner, project, Map.of("title", high, "priority", "HIGH", "status", "DOING",
                "dueDate", "2026-10-01", "assigneeId", owner.id()));
        createTask(owner, project, Map.of("title", done, "priority", "MEDIUM", "status", "DONE",
                "dueDate", "2026-09-25"));
    }

    private List<String> titles(TestUser user, String... params) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/tasks").param("projectId", String.valueOf(project));
        for (int i = 0; i < params.length; i += 2) {
            request = request.param(params[i], params[i + 1]);
        }
        JsonNode content = data(send(user, request).andExpect(status().isOk())).get("content");
        List<String> titles = new ArrayList<>();
        content.forEach(t -> titles.add(t.get("title").asText()));
        return titles;
    }

    @Test
    @DisplayName("keyword 는 제목 / 설명을 대소문자 무시로 찾는다")
    void keyword_caseInsensitive_titleAndDescription() throws Exception {
        assertThat(titles(owner, "keyword", "login")).containsExactly(login);      // 제목과 설명 모두 일치해도 1건
        assertThat(titles(owner, "keyword", "PAGE BROKEN")).containsExactly(login); // 설명만 일치
    }

    @Test
    @DisplayName("keyword 의 % 와 _ 는 와일드카드가 아니라 글자다")
    void keyword_wildcardsAreLiteral() throws Exception {
        assertThat(titles(owner, "keyword", "%")).containsExactly(percent);
        assertThat(titles(owner, "keyword", "_")).containsExactly(percent);
        assertThat(titles(owner, "keyword", "50%_off")).containsExactly(percent);
    }

    @Test
    @DisplayName("공백뿐인 keyword 는 조건을 적용하지 않는다")
    void blankKeyword_ignored() throws Exception {
        assertThat(titles(owner, "keyword", "   ")).hasSize(4);
    }

    @Test
    @DisplayName("status / priority / assignee / 마감일 범위 필터와 조건 결합(AND)")
    void filters() throws Exception {
        assertThat(titles(owner, "status", "TODO")).containsExactlyInAnyOrder(login, percent);
        assertThat(titles(owner, "priority", "HIGH")).containsExactly(high);
        assertThat(titles(owner, "assigneeId", String.valueOf(member.id()))).containsExactly(login);
        assertThat(titles(owner, "dueFrom", "2026-09-30", "dueTo", "2026-10-05")).containsExactly(high);
        assertThat(titles(owner, "dueFrom", "2026-10-01", "dueTo", "2026-10-01")).containsExactly(high); // 양 끝 포함
        assertThat(titles(owner, "status", "TODO", "priority", "MEDIUM")).containsExactly(login);
    }

    @Test
    @DisplayName("생성일 범위는 양 끝 날짜를 하루 끝까지 포함한다")
    void createdRange_inclusive() throws Exception {
        jdbc.update("UPDATE tasks SET created_at = TIMESTAMP '2020-01-01 23:59:59' WHERE title = ?", done);

        assertThat(titles(owner, "createdFrom", "2020-01-01", "createdTo", "2020-01-01")).containsExactly(done);
        assertThat(titles(owner, "createdTo", "2019-12-31")).isEmpty();
        assertThat(titles(owner, "createdFrom", "2020-01-02")).doesNotContain(done).hasSize(3);
    }

    @Test
    @DisplayName("Priority 정렬은 문자열이 아니라 LOW < MEDIUM < HIGH 의미 순서")
    void sortByPriority_semantic() throws Exception {
        List<String> desc = titles(owner, "sort", "PRIORITY");
        assertThat(desc.get(0)).isEqualTo(high);
        assertThat(desc.get(3)).isEqualTo(percent);

        List<String> asc = titles(owner, "sort", "PRIORITY", "direction", "ASC");
        assertThat(asc.get(0)).isEqualTo(percent);
        assertThat(asc.get(3)).isEqualTo(high);
    }

    @Test
    @DisplayName("DueDate 정렬에서 마감일 없는 Task 는 방향과 무관하게 맨 뒤")
    void sortByDueDate_nullsLast() throws Exception {
        assertThat(titles(owner, "sort", "DUE_DATE", "direction", "ASC"))
                .containsExactly(done, high, login, percent);
        assertThat(titles(owner, "sort", "DUE_DATE", "direction", "DESC"))
                .containsExactly(login, high, done, percent);
    }

    @Test
    @DisplayName("UpdatedAt 정렬 — 방금 상태를 바꾼 Task 가 맨 앞")
    void sortByUpdatedAt() throws Exception {
        jdbc.update("UPDATE tasks SET updated_at = created_at - INTERVAL '1 day' WHERE project_id = ?", project);
        Long percentId = jdbc.queryForObject("SELECT id FROM tasks WHERE title = ?", Long.class, percent);
        send(owner, org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .patch("/api/tasks/{id}/status", percentId), Map.of("status", "DOING"))
                .andExpect(status().isOk());

        assertThat(titles(owner, "sort", "UPDATED_AT").get(0)).isEqualTo(percent);
    }

    @Test
    @DisplayName("정렬 화이트리스트 밖의 값 / SQL 조각은 400 과 고정 문구 — 내부 메시지를 노출하지 않는다")
    void invalidSort_400() throws Exception {
        for (String sort : new String[]{"FOO", "ID; DROP TABLE tasks", "created_at"}) {
            send(owner, get("/api/tasks").param("sort", sort))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fields[0].field").value("sort"))
                    .andExpect(jsonPath("$.error.fields[0].message").value("허용되지 않는 값입니다."));
        }
        Long tasks = jdbc.queryForObject("SELECT COUNT(*) FROM tasks", Long.class);
        assertThat(tasks).isPositive();
    }

    @Test
    @DisplayName("잘못된 값 / 날짜 범위 역전은 400")
    void invalidParams_400() throws Exception {
        send(owner, get("/api/tasks").param("status", "FOO")).andExpect(status().isBadRequest());
        send(owner, get("/api/tasks").param("dueFrom", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fields[0].message").value("허용되지 않는 값입니다."));
        send(owner, get("/api/tasks").param("dueFrom", "2026-10-10").param("dueTo", "2026-10-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fields[0].field").value("dueRangeValid"));
    }

    @Test
    @DisplayName("외부인이 ?admin=true&viewerId=소유자 를 붙여도 남의 Task 는 보이지 않는다")
    void viewerSpoofing_ignored() throws Exception {
        TestUser outsider = newUser();

        assertThat(titles(outsider)).isEmpty();
        assertThat(titles(outsider, "admin", "true", "viewerId", String.valueOf(owner.id()))).isEmpty();
    }

    @Test
    @DisplayName("멤버는 참여 Project 의 Task 를 검색할 수 있고, ADMIN 은 전체를 검색한다")
    void memberAndAdmin_search() throws Exception {
        TestUser admin = newAdmin();

        assertThat(titles(member)).hasSize(4);
        assertThat(titles(admin)).hasSize(4);
        long adminTotal = data(send(admin, get("/api/tasks"))).get("totalElements").asLong();
        assertThat(adminTotal).isEqualTo(jdbc.queryForObject("SELECT COUNT(*) FROM tasks", Long.class));
    }
}
