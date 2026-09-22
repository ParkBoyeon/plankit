package com.jiralite.backend.integration;

import com.jiralite.backend.mapper.TaskMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 트랜잭션 경계 / 경합 방어선 검증. 실패를 일부러 주입해야 하므로 TaskMapper 를 mock 으로 바꾼다.
 * bean 구성이 달라 다른 테스트와 컨텍스트(컨테이너)를 공유하지 않는다 — 이 클래스는 API 로 Task 를 만들지 않는다.
 */
@DisplayName("Transaction / 경합")
class TransactionIntegrationTest extends IntegrationTestSupport {

    @MockitoBean
    private TaskMapper taskMapper;

    @Test
    @DisplayName("멤버 제거 중 담당 해제가 실패하면 멤버 삭제도 롤백된다 (@Transactional)")
    void removeMember_rollsBack_whenClearAssigneeFails() throws Exception {
        TestUser owner = newUser();
        TestUser member = newUser();
        long project = createProject(owner);
        addMember(owner, project, member);
        given(taskMapper.clearAssignee(any(), any())).willThrow(new RuntimeException("injected failure"));

        send(owner, delete("/api/projects/{id}/members/{userId}", project, member.id()))
                .andExpect(status().isInternalServerError());

        Long rows = jdbc.queryForObject(
                "SELECT COUNT(*) FROM project_members WHERE project_id = ? AND user_id = ?",
                Long.class, project, member.id());
        assertThat(rows).as("멤버 행이 롤백되어 남아 있어야 한다").isEqualTo(1);
    }

    @Test
    @DisplayName("확인 직후 Task 가 생긴 경합 — FK 위반도 500 이 아니라 같은 409 PROJECT_HAS_TASKS")
    void deleteProject_fkViolation_becomes409() throws Exception {
        TestUser owner = newUser();
        long project = createProject(owner);
        // 사전 확인은 "Task 없음" 이라고 답하지만(mock 기본값 false), 실제로는 Task 가 있다 = 확인과 DELETE 사이의 경합
        jdbc.update("INSERT INTO tasks (project_id, title, status, priority) VALUES (?, 'race', 'TODO', 'LOW')", project);

        send(owner, delete("/api/projects/{id}", project))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("PROJECT_HAS_TASKS"));

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM projects WHERE id = ?", Long.class, project)).isEqualTo(1);
    }
}
