package com.jiralite.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Project Ownership")
class ProjectOwnershipIntegrationTest extends IntegrationTestSupport {

    private List<Long> projectIds(TestUser user) throws Exception {
        JsonNode content = data(send(user, get("/api/projects").param("size", "100"))).get("content");
        List<Long> ids = new ArrayList<>();
        content.forEach(p -> ids.add(p.get("id").asLong()));
        return ids;
    }

    @Test
    @DisplayName("소유자는 Access Token 사용자로 기록되고, body 의 ownerId 는 무시된다")
    void owner_comesFromToken() throws Exception {
        TestUser a = newUser();
        TestUser b = newUser();
        String name = unique("P");

        send(a, post("/api/projects"), Map.of("name", name, "status", "READY", "ownerId", b.id()))
                .andExpect(status().isOk());

        Long ownerId = jdbc.queryForObject("SELECT owner_id FROM projects WHERE name = ?", Long.class, name);
        assertThat(ownerId).isEqualTo(a.id());
    }

    @Test
    @DisplayName("남의 Project 는 조회 / 수정 / 삭제 모두 없는 것과 같은 404")
    void othersProject_404() throws Exception {
        TestUser a = newUser();
        TestUser b = newUser();
        long bProject = createProject(b);

        send(a, get("/api/projects/{id}", bProject))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("PROJECT_NOT_FOUND"));
        send(a, put("/api/projects/{id}", bProject), Map.of("name", "hack", "status", "READY"))
                .andExpect(status().isNotFound());
        send(a, delete("/api/projects/{id}", bProject)).andExpect(status().isNotFound());
        send(a, get("/api/projects/{id}", Long.MAX_VALUE)).andExpect(status().isNotFound());

        String name = jdbc.queryForObject("SELECT name FROM projects WHERE id = ?", String.class, bProject);
        assertThat(name).isNotEqualTo("hack");
    }

    @Test
    @DisplayName("목록은 자기 것만, ADMIN 은 남의 것도 본다")
    void list_isFiltered() throws Exception {
        TestUser a = newUser();
        TestUser b = newUser();
        TestUser admin = newAdmin();
        long aProject = createProject(a);
        long bProject = createProject(b);

        assertThat(projectIds(a)).contains(aProject).doesNotContain(bProject);
        assertThat(projectIds(b)).contains(bProject).doesNotContain(aProject);

        send(admin, get("/api/projects/{id}", aProject)).andExpect(status().isOk());
        long adminTotal = data(send(admin, get("/api/projects"))).get("totalElements").asLong();
        Long dbTotal = jdbc.queryForObject("SELECT COUNT(*) FROM projects", Long.class);
        assertThat(adminTotal).isEqualTo(dbTotal);
    }

    @Test
    @DisplayName("소속 Task 가 있으면 삭제는 409 PROJECT_HAS_TASKS 이고 아무것도 지워지지 않는다")
    void delete_withTasks_409() throws Exception {
        TestUser owner = newUser();
        long project = createProject(owner);
        long task = createTask(owner, project, Map.of());

        send(owner, delete("/api/projects/{id}", project))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("PROJECT_HAS_TASKS"));

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM projects WHERE id = ?", Long.class, project)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tasks WHERE id = ?", Long.class, task)).isEqualTo(1);

        send(owner, delete("/api/tasks/{id}", task)).andExpect(status().isOk());
        send(owner, delete("/api/projects/{id}", project)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM projects WHERE id = ?", Long.class, project)).isZero();
    }

    @Test
    @DisplayName("권한 검사가 먼저다 — 남의 Project 는 Task 가 있어도 409 가 아니라 404")
    void delete_othersProjectWithTasks_404() throws Exception {
        TestUser owner = newUser();
        TestUser other = newUser();
        long project = createProject(owner);
        createTask(owner, project, Map.of());

        send(other, delete("/api/projects/{id}", project))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("PROJECT_NOT_FOUND"));
    }

    @Test
    @DisplayName("ADMIN 이 남의 Project 를 수정해도 소유자는 바뀌지 않는다")
    void adminUpdate_keepsOwner() throws Exception {
        TestUser a = newUser();
        TestUser admin = newAdmin();
        long project = createProject(a);

        send(admin, put("/api/projects/{id}", project), Map.of("name", unique("renamed"), "status", "ACTIVE"))
                .andExpect(status().isOk());

        Long ownerId = jdbc.queryForObject("SELECT owner_id FROM projects WHERE id = ?", Long.class, project);
        assertThat(ownerId).isEqualTo(a.id());
    }
}
