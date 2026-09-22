package com.jiralite.backend.integration;

import com.jiralite.backend.mapper.TaskMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 트랜잭션 경계 검증. 실패를 일부러 주입해야 하므로 TaskMapper 를 mock 으로 바꾼다.
 * bean 구성이 달라 다른 테스트와 컨텍스트(컨테이너)를 공유하지 않는다 — 이 클래스는 Task 를 만들지 않는다.
 */
@DisplayName("Transaction")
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
}
