package com.jiralite.backend.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Task Ownership / 담당자 / 상태 변경")
class TaskIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("참여하지 않은 Project 에는 Task 를 만들 수 없다 — 404 PROJECT_NOT_FOUND")
    void create_inOthersProject_404() throws Exception {
        TestUser a = newUser();
        TestUser b = newUser();
        long bProject = createProject(b);

        send(a, post("/api/tasks"), taskBody(bProject, unique("T"), Map.of()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("PROJECT_NOT_FOUND"));
    }

    @Test
    @DisplayName("남의 Task 는 조회 / 수정 / 상태 변경 / 삭제 모두 404 TASK_NOT_FOUND")
    void othersTask_404() throws Exception {
        TestUser a = newUser();
        TestUser b = newUser();
        long bProject = createProject(b);
        long bTask = createTask(b, bProject, Map.of());

        send(a, get("/api/tasks/{id}", bTask))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("TASK_NOT_FOUND"));
        send(a, put("/api/tasks/{id}", bTask), taskBody(bProject, unique("T"), Map.of()))
                .andExpect(status().isNotFound());
        send(a, patch("/api/tasks/{id}/status", bTask), Map.of("status", "DONE"))
                .andExpect(status().isNotFound());
        send(a, delete("/api/tasks/{id}", bTask)).andExpect(status().isNotFound());

        assertThat(jdbc.queryForObject("SELECT status FROM tasks WHERE id = ?", String.class, bTask))
                .isEqualTo("TODO");
    }

    @Test
    @DisplayName("자기 Task 를 남의 Project 로 옮길 수 없다 — 404 PROJECT_NOT_FOUND, DB 는 그대로")
    void move_toOthersProject_404() throws Exception {
        TestUser a = newUser();
        TestUser b = newUser();
        long aProject = createProject(a);
        long bProject = createProject(b);
        long task = createTask(a, aProject, Map.of());

        send(a, put("/api/tasks/{id}", task), taskBody(bProject, unique("T"), Map.of()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("PROJECT_NOT_FOUND"));

        assertThat(jdbc.queryForObject("SELECT project_id FROM tasks WHERE id = ?", Long.class, task))
                .isEqualTo(aProject);
    }

    @Test
    @DisplayName("멤버는 Project 의 Task 를 만들고 고칠 수 있다")
    void member_canWriteTasks() throws Exception {
        TestUser owner = newUser();
        TestUser member = newUser();
        long project = createProject(owner);
        addMember(owner, project, member);

        long task = createTask(member, project, Map.of());
        send(member, put("/api/tasks/{id}", task), taskBody(project, unique("T"), Map.of("priority", "HIGH")))
                .andExpect(status().isOk());
        send(owner, get("/api/tasks/{id}", task)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("담당자는 그 Project 의 참여자만 — 외부인 / 비참여 ADMIN 은 400 INVALID_ASSIGNEE")
    void assignee_mustBeParticipant() throws Exception {
        TestUser owner = newUser();
        TestUser outsider = newUser();
        TestUser admin = newAdmin();
        long project = createProject(owner);

        send(owner, post("/api/tasks"), taskBody(project, unique("T"), Map.of("assigneeId", outsider.id())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_ASSIGNEE"));
        send(admin, post("/api/tasks"), taskBody(project, unique("T"), Map.of("assigneeId", admin.id())))
                .andExpect(status().isBadRequest());
        send(owner, post("/api/tasks"), taskBody(project, unique("T"), Map.of("assigneeId", owner.id())))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("PATCH status 는 상태만 바꾸고 updatedAt 을 갱신한다")
    void patchStatus_changesOnlyStatus() throws Exception {
        TestUser owner = newUser();
        long project = createProject(owner);
        String title = unique("T");
        long task = createTask(owner, project, Map.of("title", title, "priority", "HIGH"));
        jdbc.update("UPDATE tasks SET updated_at = created_at - INTERVAL '1 hour' WHERE id = ?", task);

        send(owner, patch("/api/tasks/{id}/status", task), Map.of("status", "DONE"))
                .andExpect(status().isOk());

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT status, priority, title, updated_at > created_at AS touched FROM tasks WHERE id = ?", task);
        assertThat(row.get("status")).isEqualTo("DONE");
        assertThat(row.get("priority")).isEqualTo("HIGH");
        assertThat(row.get("title")).isEqualTo(title);
        assertThat(row.get("touched")).isEqualTo(true);
    }

    @Test
    @DisplayName("PATCH status — 없는 값은 400, 누락은 400 VALIDATION_FAILED")
    void patchStatus_validation() throws Exception {
        TestUser owner = newUser();
        long project = createProject(owner);
        long task = createTask(owner, project, Map.of());

        send(owner, patch("/api/tasks/{id}/status", task), Map.of("status", "FOO"))
                .andExpect(status().isBadRequest());
        send(owner, patch("/api/tasks/{id}/status", task), Map.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }
}
