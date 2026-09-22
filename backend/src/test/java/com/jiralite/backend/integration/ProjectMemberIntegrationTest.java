package com.jiralite.backend.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Project 멤버십")
class ProjectMemberIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("멤버는 Project 를 읽을 수 있지만 수정 / 삭제 / 멤버 관리는 403")
    void member_canReadButNotManage() throws Exception {
        TestUser owner = newUser();
        TestUser member = newUser();
        TestUser outsider = newUser();
        long project = createProject(owner);
        addMember(owner, project, member);

        send(member, get("/api/projects/{id}", project)).andExpect(status().isOk());
        send(member, put("/api/projects/{id}", project), Map.of("name", "x", "status", "READY"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("PROJECT_FORBIDDEN"));
        send(member, delete("/api/projects/{id}", project)).andExpect(status().isForbidden());
        send(member, post("/api/projects/{id}/members", project), Map.of("loginId", outsider.loginId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("비참여자는 멤버 목록 / 추가 모두 404 — 존재를 알려주지 않는다")
    void outsider_404() throws Exception {
        TestUser owner = newUser();
        TestUser outsider = newUser();
        long project = createProject(owner);

        send(outsider, get("/api/projects/{id}/members", project)).andExpect(status().isNotFound());
        send(outsider, post("/api/projects/{id}/members", project), Map.of("loginId", outsider.loginId()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("참여자 목록은 OWNER 먼저, 그다음 MEMBER")
    void participants_ownerFirst() throws Exception {
        TestUser owner = newUser();
        TestUser member = newUser();
        long project = createProject(owner);
        addMember(owner, project, member);

        send(member, get("/api/projects/{id}/members", project))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].userId").value(owner.id()))
                .andExpect(jsonPath("$.data[0].role").value("OWNER"))
                .andExpect(jsonPath("$.data[1].userId").value(member.id()))
                .andExpect(jsonPath("$.data[1].role").value("MEMBER"));
    }

    @Test
    @DisplayName("추가 실패 — 중복 409 / 소유자 본인 409 / 없는 아이디 404, 아이디는 대소문자 무시")
    void add_failures() throws Exception {
        TestUser owner = newUser();
        TestUser member = newUser();
        long project = createProject(owner);

        send(owner, post("/api/projects/{id}/members", project), Map.of("loginId", member.loginId().toUpperCase()))
                .andExpect(status().isOk());
        send(owner, post("/api/projects/{id}/members", project), Map.of("loginId", member.loginId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("MEMBER_ALREADY_EXISTS"));
        send(owner, post("/api/projects/{id}/members", project), Map.of("loginId", owner.loginId()))
                .andExpect(status().isConflict());
        send(owner, post("/api/projects/{id}/members", project), Map.of("loginId", unique("nobody")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("멤버를 제거하면 접근이 끊기고, 그 사람이 맡던 Task 의 담당이 해제된다")
    void remove_revokesAccessAndClearsAssignee() throws Exception {
        TestUser owner = newUser();
        TestUser member = newUser();
        long project = createProject(owner);
        addMember(owner, project, member);
        long task = createTask(member, project, Map.of("assigneeId", member.id()));
        long ownerTask = createTask(owner, project, Map.of("assigneeId", owner.id()));

        send(owner, delete("/api/projects/{id}/members/{userId}", project, member.id()))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT assignee_id FROM tasks WHERE id = ?", Long.class, task)).isNull();
        assertThat(jdbc.queryForObject("SELECT assignee_id FROM tasks WHERE id = ?", Long.class, ownerTask))
                .isEqualTo(owner.id());
        send(member, get("/api/projects/{id}", project)).andExpect(status().isNotFound());
        send(member, get("/api/tasks/{id}", task)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("멤버 제거는 멱등하다 — 이미 없는 멤버 / 소유자 id 모두 200, 소유자 담당은 유지")
    void remove_isIdempotent() throws Exception {
        TestUser owner = newUser();
        TestUser member = newUser();
        long project = createProject(owner);
        long ownerTask = createTask(owner, project, Map.of("assigneeId", owner.id()));
        addMember(owner, project, member);

        send(owner, delete("/api/projects/{id}/members/{userId}", project, member.id())).andExpect(status().isOk());
        send(owner, delete("/api/projects/{id}/members/{userId}", project, member.id())).andExpect(status().isOk());
        send(owner, delete("/api/projects/{id}/members/{userId}", project, owner.id())).andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT assignee_id FROM tasks WHERE id = ?", Long.class, ownerTask))
                .isEqualTo(owner.id());
    }
}
