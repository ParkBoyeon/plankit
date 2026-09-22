package com.jiralite.backend.controller;
import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.PageQuery;
import com.jiralite.backend.dto.PageResponse;
import com.jiralite.backend.dto.TaskRequest;
import com.jiralite.backend.dto.TaskResponse;
import com.jiralite.backend.dto.TaskSearchCondition;
import com.jiralite.backend.dto.TaskStatusRequest;
import com.jiralite.backend.security.AuthUser;
import com.jiralite.backend.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Tag(name = "Task", description = "태스크 CRUD / 검색 / 필터 / 정렬. 접근 가능 여부는 소속 프로젝트의 참여자(소유자 + 멤버)를 따른다.")
public class TaskController {
    private final TaskService taskService;

    @Operation(
            summary = "태스크 검색 / 목록",
            description = """
                    일반 사용자는 참여 중인(소유 또는 멤버) 프로젝트의 태스크만, ADMIN은 전체를 대상으로 한다.
                    모든 조건은 선택이며 지정한 것끼리 AND로 결합한다. 조건이 없으면 전체 목록이다.

                    - keyword: 제목 / 설명 부분 일치, 대소문자 무시. % _ 는 와일드카드가 아니라 글자로 취급한다
                    - status / priority / projectId / assigneeId: 일치
                    - dueFrom ~ dueTo, createdFrom ~ createdTo: 날짜 범위(양 끝 포함, yyyy-MM-dd). from이 to보다 늦으면 400
                    - sort: CREATED_AT(기본) / UPDATED_AT / PRIORITY / DUE_DATE
                    - direction: DESC(기본) / ASC
                    PRIORITY 정렬은 LOW < MEDIUM < HIGH 의미 순서다. DUE_DATE 정렬에서 마감일 없는 태스크는 항상 뒤에 온다.
                    같은 정렬 값끼리는 id 순이다.

                    참여하지 않은 projectId로 거르면 빈 목록이다(존재 여부를 알려주지 않는다).
                    목록에 없는 값(예: status=FOO)은 400 VALIDATION_FAILED.

                    Pagination: page(0부터, 기본 0, 최대 10000) / size(기본 20, 1~100).
                    data는 { content, page, size, totalElements, totalPages, hasNext } 이다.
                    totalElements는 같은 검색 조건의 전체 개수다. 동률은 id로 고정되어 페이지를 넘겨도 순서가 흔들리지 않는다.
                    """
    )
    @GetMapping
    public ApiResponse<PageResponse<TaskResponse>> search(@Valid @ParameterObject @ModelAttribute TaskSearchCondition condition,
                                                          @Valid @ParameterObject @ModelAttribute PageQuery pageQuery,
                                                          @AuthenticationPrincipal AuthUser user) {
        return ApiResponse.success(taskService.search(condition, pageQuery, user));
    }

    @Operation(
            summary = "태스크 단건 조회",
            description = """
                    존재하지 않는 id면 404 TASK_NOT_FOUND를 반환한다.
                    참여하지 않은 프로젝트에 속한 태스크도 같은 404다.
                    """
    )
    @GetMapping("/{id}")
    public ApiResponse<TaskResponse> findById(
            @Parameter(description = "태스크 id", example = "1") @PathVariable Long id,
            @AuthenticationPrincipal AuthUser user
    ) {
        return ApiResponse.success(taskService.findById(id, user));
    }

    @Operation(
            summary = "태스크 생성",
            description = """
                    생성 결과를 body로 돌려주지 않는다. data는 null이다.
                    projectId는 필수다. 없는 프로젝트나 참여하지 않은 프로젝트면 404 PROJECT_NOT_FOUND다.
                    assigneeId는 선택이며, 그 프로젝트의 참여자(소유자 / 멤버)가 아니면 400 INVALID_ASSIGNEE.
                    """
    )
    @PostMapping
    public ApiResponse<Void> insert(@RequestBody @Valid TaskRequest taskRequest,
                                    @AuthenticationPrincipal AuthUser user) {
        taskService.insert(taskRequest, user);
        return ApiResponse.success(null);
    }

    @Operation(
            summary = "태스크 수정",
            description = """
                    전체 필드를 교체한다(PUT). assigneeId를 빼거나 null로 보내면 담당자가 해제된다.
                    태스크가 없거나 참여하지 않은 프로젝트의 것이면 404 TASK_NOT_FOUND.
                    projectId가 없는 프로젝트나 참여하지 않은 프로젝트면 404 PROJECT_NOT_FOUND
                    — 자기 태스크를 남의 프로젝트로 옮길 수 없다.
                    담당자는 옮겨 간 뒤의 프로젝트 기준으로 참여자여야 한다(아니면 400 INVALID_ASSIGNEE).
                    """
    )
    @PutMapping("/{id}")
    public ApiResponse<Void> update(
            @Parameter(description = "태스크 id", example = "1") @PathVariable Long id,
            @RequestBody @Valid TaskRequest taskRequest,
            @AuthenticationPrincipal AuthUser user
    ) {
        taskService.update(id, taskRequest, user);
        return ApiResponse.success(null);
    }

    @Operation(
            summary = "태스크 상태 변경",
            description = """
                    상태(TODO / DOING / DONE)만 바꾼다. 다른 필드는 그대로이며 updatedAt이 갱신된다.
                    접근 규칙은 수정과 같다(참여하지 않은 프로젝트의 태스크면 404 TASK_NOT_FOUND).
                    """
    )
    @PatchMapping("/{id}/status")
    public ApiResponse<Void> updateStatus(
            @Parameter(description = "태스크 id", example = "1") @PathVariable Long id,
            @RequestBody @Valid TaskStatusRequest request,
            @AuthenticationPrincipal AuthUser user
    ) {
        taskService.updateStatus(id, request.getStatus(), user);
        return ApiResponse.success(null);
    }

    @Operation(
            summary = "태스크 삭제",
            description = "존재하지 않거나 참여하지 않은 프로젝트의 것이면 404."
    )
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @Parameter(description = "태스크 id", example = "1") @PathVariable Long id,
            @AuthenticationPrincipal AuthUser user
    ){
        taskService.delete(id, user);
        return ApiResponse.success(null);
    }

}
