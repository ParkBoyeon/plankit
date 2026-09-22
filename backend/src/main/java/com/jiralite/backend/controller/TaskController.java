package com.jiralite.backend.controller;
import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.TaskRequest;
import com.jiralite.backend.dto.TaskResponse;
import com.jiralite.backend.security.AuthUser;
import com.jiralite.backend.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Tag(name = "Task", description = "태스크 CRUD. 접근 가능 여부는 소속 프로젝트의 소유자를 따른다.")
public class TaskController {
    private final TaskService taskService;

    @Operation(
            summary = "태스크 목록 조회",
            description = """
                    일반 사용자는 자기 소유 프로젝트의 태스크만, ADMIN은 전체 태스크를 받는다.
                    projectId로 거르거나 검색 / 정렬 / Pagination을 하는 기능은 아직 없다.
                    """
    )
    @GetMapping
    public ApiResponse<List<TaskResponse>> findAll(@AuthenticationPrincipal AuthUser user) {
        return ApiResponse.success(taskService.findAll(user));
    }

    @Operation(
            summary = "태스크 단건 조회",
            description = """
                    존재하지 않는 id면 404 TASK_NOT_FOUND를 반환한다.
                    다른 사용자의 프로젝트에 속한 태스크도 같은 404다.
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
                    projectId는 필수다. 없는 프로젝트나 다른 사용자의 프로젝트를 가리키면 404 PROJECT_NOT_FOUND다.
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
                    전체 필드를 교체한다(PUT).
                    태스크가 없거나 다른 사용자의 것이면 404 TASK_NOT_FOUND.
                    projectId가 없는 프로젝트나 다른 사용자의 프로젝트면 404 PROJECT_NOT_FOUND
                    — 자기 태스크를 남의 프로젝트로 옮길 수 없다.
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
            summary = "태스크 삭제",
            description = "존재하지 않거나 다른 사용자의 것이면 404."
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
