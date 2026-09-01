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
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Tag(name = "Project", description = "프로젝트 CRUD")
public class ProjectController {
    private final ProjectService projectService;

    @Operation(
            summary = "프로젝트 목록 조회",
            description = "전체 프로젝트를 반환한다. 아직 정렬과 Pagination이 없다."
    )
    @GetMapping
    public ApiResponse<List<ProjectResponse>> findAll(@AuthenticationPrincipal AuthUser user) {
        log.debug("current user: id={}, role={}", user.id(), user.role());
        return ApiResponse.success(projectService.findAll());
    }

    @Operation(
            summary = "프로젝트 단건 조회",
            description = "존재하지 않는 id면 404 PROJECT_NOT_FOUND를 반환한다."
    )
    @GetMapping("/{id}")
    public ApiResponse<ProjectResponse> findById(
            @Parameter(description = "프로젝트 id", example = "1") @PathVariable Long id
    ) {
        return ApiResponse.success(projectService.findById(id));
    }

    @Operation(
            summary = "프로젝트 생성",
            description = """
                    생성 결과를 body로 돌려주지 않는다. data는 null이다.
                    endDate는 startDate보다 앞설 수 없다.
                    """
    )
    @PostMapping
    public ApiResponse<Void> insert(@RequestBody @Valid ProjectRequest projectRequest) {
        projectService.insert(projectRequest);
        return ApiResponse.success(null);
    }

    @Operation(
            summary = "프로젝트 수정",
            description = "전체 필드를 교체한다(PUT). 존재하지 않는 id면 404."
    )
    @PutMapping("/{id}")
    public ApiResponse<Void> update(
            @Parameter(description = "프로젝트 id", example = "1") @PathVariable Long id,
            @RequestBody @Valid ProjectRequest projectRequest
    ) {
        projectService.update(id, projectRequest);
        return ApiResponse.success(null);
    }

    @Operation(
            summary = "프로젝트 삭제",
            description = """
                    존재하지 않는 id면 404.
                    소속 Task가 있으면 tasks.project_id의 FK 제약에 걸린다 (ON DELETE 미지정).
                    """
    )
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @Parameter(description = "프로젝트 id", example = "1") @PathVariable Long id
    ) {
        projectService.delete(id);
        return ApiResponse.success(null);
    }
}
