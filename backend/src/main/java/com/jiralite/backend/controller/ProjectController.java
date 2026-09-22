package com.jiralite.backend.controller;

import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.PageQuery;
import com.jiralite.backend.dto.PageResponse;
import com.jiralite.backend.dto.ProjectRequest;
import com.jiralite.backend.dto.ProjectResponse;
import com.jiralite.backend.security.AuthUser;
import com.jiralite.backend.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Tag(name = "Project", description = "프로젝트 CRUD. 조회는 참여자(소유자 + 멤버), 수정 / 삭제는 소유자. ADMIN은 전체.")
public class ProjectController {
    private final ProjectService projectService;

    @Operation(
            summary = "프로젝트 목록 조회",
            description = """
                    일반 사용자는 소유하거나 멤버인 프로젝트만, ADMIN은 전체 프로젝트를 받는다.
                    ownerId로 내가 소유자인지(수정 / 삭제 / 멤버 관리 가능 여부) 판단할 수 있다.

                    Pagination: page(0부터, 기본 0, 최대 10000) / size(기본 20, 1~100).
                    data는 { content, page, size, totalElements, totalPages, hasNext } 이다.
                    정렬은 시작일 → 종료일 → 생성일 → id 순으로 고정이다.
                    """
    )
    @GetMapping
    public ApiResponse<PageResponse<ProjectResponse>> findAll(@Valid @ParameterObject @ModelAttribute PageQuery pageQuery,
                                                              @AuthenticationPrincipal AuthUser user) {
        return ApiResponse.success(projectService.findAll(user, pageQuery));
    }

    @Operation(
            summary = "프로젝트 단건 조회",
            description = """
                    존재하지 않는 id면 404 PROJECT_NOT_FOUND를 반환한다.
                    참여하지 않은 프로젝트도 같은 404다 — 존재 여부를 알려주지 않기 위해서다. 멤버와 ADMIN은 조회 가능.
                    """
    )
    @GetMapping("/{id}")
    public ApiResponse<ProjectResponse> findById(
            @Parameter(description = "프로젝트 id", example = "1") @PathVariable Long id,
            @AuthenticationPrincipal AuthUser user
    ) {
        return ApiResponse.success(projectService.findById(id, user));
    }

    @Operation(
            summary = "프로젝트 생성",
            description = """
                    생성 결과를 body로 돌려주지 않는다. data는 null이다.
                    endDate는 startDate보다 앞설 수 없다.
                    소유자는 요청한 사용자(Access Token)로 기록된다. body에 ownerId를 보내도 무시된다.
                    """
    )
    @PostMapping
    public ApiResponse<Void> insert(@RequestBody @Valid ProjectRequest projectRequest,
                                    @AuthenticationPrincipal AuthUser user) {
        projectService.insert(projectRequest, user);
        return ApiResponse.success(null);
    }

    @Operation(
            summary = "프로젝트 수정",
            description = """
                    전체 필드를 교체한다(PUT). 소유자와 ADMIN만 가능하다.
                    존재하지 않거나 참여하지 않은 프로젝트면 404, 멤버가 시도하면 403 PROJECT_FORBIDDEN
                    (멤버는 이미 존재를 알고 있으므로 404로 숨기지 않는다).
                    소유자는 바뀌지 않는다. ADMIN이 수정해도 원래 소유자가 유지된다.
                    """
    )
    @PutMapping("/{id}")
    public ApiResponse<Void> update(
            @Parameter(description = "프로젝트 id", example = "1") @PathVariable Long id,
            @RequestBody @Valid ProjectRequest projectRequest,
            @AuthenticationPrincipal AuthUser user
    ) {
        projectService.update(id, projectRequest, user);
        return ApiResponse.success(null);
    }

    @Operation(
            summary = "프로젝트 삭제",
            description = """
                    소유자와 ADMIN만 가능하다. 존재하지 않거나 참여하지 않은 프로젝트면 404, 멤버가 시도하면 403.
                    멤버 목록은 함께 삭제된다.
                    소속 Task가 하나라도 있으면 409 PROJECT_HAS_TASKS이며 아무것도 삭제되지 않는다.
                    Task를 함께 지우지 않는다 — Task를 먼저 삭제한 뒤 다시 요청한다.
                    """
    )
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @Parameter(description = "프로젝트 id", example = "1") @PathVariable Long id,
            @AuthenticationPrincipal AuthUser user
    ) {
        projectService.delete(id, user);
        return ApiResponse.success(null);
    }
}
