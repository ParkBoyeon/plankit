package com.jiralite.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Pagination")
class PaginationIntegrationTest extends IntegrationTestSupport {

    // 목록 API 를 거치지 않고 빠르게 채운다 — 이 테스트의 관심사는 읽기 경로다
    private void insertTasks(long projectId, int count, String prefix, String priority) {
        for (int i = 0; i < count; i++) {
            jdbc.update("INSERT INTO tasks (project_id, title, status, priority) VALUES (?, ?, 'TODO', ?)",
                    projectId, prefix + i, priority);
        }
    }

    private JsonNode page(TestUser user, long projectId, int page, int size, String... extra) throws Exception {
        var request = get("/api/tasks")
                .param("projectId", String.valueOf(projectId))
                .param("page", String.valueOf(page))
                .param("size", String.valueOf(size));
        for (int i = 0; i < extra.length; i += 2) {
            request = request.param(extra[i], extra[i + 1]);
        }
        return data(send(user, request).andExpect(status().isOk()));
    }

    private List<Long> ids(JsonNode page) {
        List<Long> ids = new ArrayList<>();
        page.get("content").forEach(t -> ids.add(t.get("id").asLong()));
        return ids;
    }

    @Test
    @DisplayName("25건을 size=10 으로 나누면 10 / 10 / 5, 메타데이터가 맞다")
    void pageMetadata() throws Exception {
        TestUser owner = newUser();
        long project = createProject(owner);
        insertTasks(project, 25, unique("t"), "MEDIUM");

        JsonNode first = page(owner, project, 0, 10);
        assertThat(first.get("content")).hasSize(10);
        assertThat(first.get("page").asInt()).isZero();
        assertThat(first.get("size").asInt()).isEqualTo(10);
        assertThat(first.get("totalElements").asLong()).isEqualTo(25);
        assertThat(first.get("totalPages").asInt()).isEqualTo(3);
        assertThat(first.get("hasNext").asBoolean()).isTrue();

        JsonNode last = page(owner, project, 2, 10);
        assertThat(last.get("content")).hasSize(5);
        assertThat(last.get("hasNext").asBoolean()).isFalse();

        JsonNode beyond = page(owner, project, 3, 10);
        assertThat(beyond.get("content")).isEmpty();
        assertThat(beyond.get("hasNext").asBoolean()).isFalse();
        assertThat(beyond.get("totalElements").asLong()).isEqualTo(25);
    }

    @Test
    @DisplayName("정렬 값이 전부 같아도 페이지를 이어 붙이면 중복도 누락도 없다 (id 동률 처리)")
    void stableOrder_acrossPages_withTies() throws Exception {
        TestUser owner = newUser();
        long project = createProject(owner);
        insertTasks(project, 23, unique("tie"), "MEDIUM");
        jdbc.update("UPDATE tasks SET created_at = TIMESTAMP '2026-01-01 00:00:00' WHERE project_id = ?", project);

        for (String sort : new String[]{"CREATED_AT", "PRIORITY", "DUE_DATE"}) {
            List<Long> all = new ArrayList<>();
            for (int p = 0; p < 5; p++) {
                all.addAll(ids(page(owner, project, p, 5, "sort", sort)));
            }
            Set<Long> distinct = new HashSet<>(all);
            assertThat(all).as("sort=%s", sort).hasSize(23);
            assertThat(distinct).as("sort=%s", sort).hasSize(23);
        }
    }

    @Test
    @DisplayName("totalElements 는 검색 조건을 반영한다 (목록과 개수가 같은 WHERE 를 쓴다)")
    void totalElements_respectsFilters() throws Exception {
        TestUser owner = newUser();
        long project = createProject(owner);
        insertTasks(project, 7, unique("hi"), "HIGH");
        insertTasks(project, 4, unique("lo"), "LOW");

        JsonNode high = page(owner, project, 0, 5, "priority", "HIGH");
        assertThat(high.get("totalElements").asLong()).isEqualTo(7);
        assertThat(high.get("totalPages").asInt()).isEqualTo(2);
        assertThat(page(owner, project, 0, 5, "priority", "LOW").get("totalElements").asLong()).isEqualTo(4);
    }

    @Test
    @DisplayName("totalElements 는 조회자의 접근 범위를 반영한다 — 남의 Task 는 개수에도 안 잡힌다")
    void totalElements_respectsOwnership() throws Exception {
        TestUser owner = newUser();
        TestUser outsider = newUser();
        long project = createProject(owner);
        insertTasks(project, 3, unique("x"), "LOW");

        assertThat(page(outsider, project, 0, 10).get("totalElements").asLong()).isZero();
        assertThat(data(send(outsider, get("/api/tasks"))).get("totalElements").asLong()).isZero();
    }

    @Test
    @DisplayName("기본값은 page=0, size=20")
    void defaults() throws Exception {
        TestUser owner = newUser();
        long project = createProject(owner);
        insertTasks(project, 21, unique("d"), "LOW");

        JsonNode data = data(send(owner, get("/api/tasks").param("projectId", String.valueOf(project))));
        assertThat(data.get("page").asInt()).isZero();
        assertThat(data.get("size").asInt()).isEqualTo(20);
        assertThat(data.get("content")).hasSize(20);
        assertThat(data.get("hasNext").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("size 는 1~100, page 는 0 이상 — 벗어나면 400")
    void bounds_400() throws Exception {
        TestUser owner = newUser();

        for (String[] params : new String[][]{
                {"size", "101"}, {"size", "0"}, {"page", "-1"}, {"page", "10001"}, {"size", "abc"}}) {
            send(owner, get("/api/tasks").param(params[0], params[1]))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.fields[0].field").value(params[0]));
        }
        send(owner, get("/api/tasks").param("size", "100")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Project 목록도 페이지로 나뉜다")
    void projects_paginated() throws Exception {
        TestUser owner = newUser();
        for (int i = 0; i < 3; i++) {
            createProject(owner);
        }

        JsonNode first = data(send(owner, get("/api/projects").param("size", "2")));
        assertThat(first.get("content")).hasSize(2);
        assertThat(first.get("totalElements").asLong()).isEqualTo(3);
        assertThat(first.get("hasNext").asBoolean()).isTrue();

        JsonNode second = data(send(owner, get("/api/projects").param("size", "2").param("page", "1")));
        assertThat(second.get("content")).hasSize(1);
        assertThat(second.get("hasNext").asBoolean()).isFalse();
    }
}
