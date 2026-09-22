package com.jiralite.backend.controller;

import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.ProjectMemberRequest;
import com.jiralite.backend.dto.ProjectMemberResponse;
import com.jiralite.backend.security.AuthUser;
import com.jiralite.backend.service.ProjectMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/members")
@RequiredArgsConstructor
@Tag(name = "Project Member", description = "프로젝트 참여자(소유자 + 멤버). 조회는 참여자, 추가 / 제거는 소유자와 ADMIN.")
public class ProjectMemberController {
    private final ProjectMemberService projectMemberService;

    @Operation(
            summary = "참여자 목록",
            description = """
                    소유자(role=OWNER)를 먼저, 멤버(role=MEMBER)를 참여 순으로 반환한다.
                    담당자(assigneeId)로 지정할 수 있는 사람의 목록이기도 하다.
                    참여하지 않은 프로젝트면 404 PROJECT_NOT_FOUND.
                    """
    )
    @GetMapping
    public ApiResponse<List<ProjectMemberResponse>> findAll(
            @Parameter(description = "프로젝트 id", example = "1") @PathVariable Long projectId,
            @AuthenticationPrincipal AuthUser user
    ) {
        return ApiResponse.success(projectMemberService.findParticipants(projectId, user));
    }

    @Operation(
            summary = "멤버 추가",
            description = """
                    로그인 아이디로 멤버를 추가한다. 소유자와 ADMIN만 가능하며, 멤버가 시도하면 403 PROJECT_FORBIDDEN.
                    없는 아이디면 404 USER_NOT_FOUND, 이미 멤버이거나 소유자 본인이면 409 MEMBER_ALREADY_EXISTS.
                    멤버는 프로젝트와 소속 Task를 조회 / 생성 / 수정 / 삭제할 수 있지만,
                    프로젝트 자체의 수정 / 삭제와 멤버 관리는 할 수 없다.
                    """
    )
    @PostMapping
    public ApiResponse<Void> add(
            @Parameter(description = "프로젝트 id", example = "1") @PathVariable Long projectId,
            @RequestBody @Valid ProjectMemberRequest request,
            @AuthenticationPrincipal AuthUser user
    ) {
        projectMemberService.add(projectId, request.getLoginId(), user);
        return ApiResponse.success(null);
    }

    @Operation(
            summary = "멤버 제거",
            description = """
                    소유자와 ADMIN만 가능하다. 멤버가 아닌 userId면 아무 일도 없이 200이다(멱등).
                    제거된 멤버가 이 프로젝트에서 맡던 Task의 담당자는 해제된다.
                    소유자는 제거할 수 없다(멤버가 아니므로 200 + 변화 없음).
                    """
    )
    @DeleteMapping("/{userId}")
    public ApiResponse<Void> remove(
            @Parameter(description = "프로젝트 id", example = "1") @PathVariable Long projectId,
            @Parameter(description = "제거할 사용자 id", example = "2") @PathVariable Long userId,
            @AuthenticationPrincipal AuthUser user
    ) {
        projectMemberService.remove(projectId, userId, user);
        return ApiResponse.success(null);
    }
}
