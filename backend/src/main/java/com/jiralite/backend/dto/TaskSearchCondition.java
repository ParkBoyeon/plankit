package com.jiralite.backend.dto;

import com.jiralite.backend.domain.Priority;
import com.jiralite.backend.domain.SortDirection;
import com.jiralite.backend.domain.TaskSortField;
import com.jiralite.backend.domain.TaskStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * GET /api/tasks 의 쿼리 파라미터. 모든 항목은 선택이며 지정한 것끼리 AND 로 결합한다.
 *
 * 주의 — 이 클래스는 @ModelAttribute 로 바인딩되므로 setter 가 있는 필드는 전부 클라이언트가 채울 수 있다.
 * 조회자 정보(누가 조회하는가, ADMIN 인가)를 여기에 두면 ?admin=true 로 전체를 볼 수 있게 된다.
 * 조회자 정보는 TaskMapper.search 에 별도 파라미터로만 넘긴다.
 */
@Getter
@Setter
public class TaskSearchCondition {
    // 제목 / 설명 부분 일치 (대소문자 무시)
    @Size(max = 100)
    private String keyword;

    private TaskStatus status;
    private Priority priority;
    private Long projectId;
    private Long assigneeId;

    private LocalDate dueFrom;
    private LocalDate dueTo;
    private LocalDate createdFrom;
    private LocalDate createdTo;

    private TaskSortField sort = TaskSortField.CREATED_AT;
    private SortDirection direction = SortDirection.DESC;

    /**
     * LIKE 패턴. 사용자가 입력한 % _ \ 는 와일드카드가 아니라 글자로 취급한다.
     * 빈 문자열이나 공백만 있으면 검색 조건을 적용하지 않는다(null).
     */
    public String getKeywordPattern() {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String escaped = keyword.strip()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }

    @AssertTrue(message = "dueFrom은 dueTo보다 늦을 수 없습니다")
    public boolean isDueRangeValid() {
        return dueFrom == null || dueTo == null || !dueFrom.isAfter(dueTo);
    }

    @AssertTrue(message = "createdFrom은 createdTo보다 늦을 수 없습니다")
    public boolean isCreatedRangeValid() {
        return createdFrom == null || createdTo == null || !createdFrom.isAfter(createdTo);
    }
}
