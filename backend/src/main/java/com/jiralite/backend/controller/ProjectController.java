package com.jiralite.backend.controller;

import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.ProjectRequest;
import com.jiralite.backend.dto.ProjectResponse;
import com.jiralite.backend.security.AuthUser;
import com.jiralite.backend.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Tag(name = "Project", description = "프로젝트 CRUD. 일반 사용자는 자기 소유 프로젝트만, ADMIN은 전체에 접근한다.")
public class ProjectController {
    private final ProjectService projectService;

    @Operation(
            summary = "프로젝트 목록 조회",
            description = """
                    일반 사용자는 자기 소유 프로젝트만, ADMIN은 전체 프로젝트를 받는다.
                    아직 정렬과 Pagination이 없다.
                    """
    )
    @GetMapping
    public ApiResponse<List<ProjectResponse>> findAll(@AuthenticationPrincipal AuthUser user) {
        return ApiResponse.success(projectService.findAll(user));
    }

    @Operation(
            summary = "프로젝트 단건 조회",
            description = """
                    존재하지 않는 id면 404 PROJECT_NOT_FOUND를 반환한다.
                    다른 사용자의 프로젝트도 같은 404다 — 존재 여부를 알려주지 않기 위해서다. ADMIN은 전체 조회 가능.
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
                    전체 필드를 교체한다(PUT). 존재하지 않거나 다른 사용자의 프로젝트면 404.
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
                    존재하지 않거나 다른 사용자의 프로젝트면 404.
                    소속 Task가 있으면 tasks.project_id의 FK 제약에 걸린다 (ON DELETE 미지정).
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
