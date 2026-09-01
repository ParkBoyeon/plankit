package com.jiralite.backend.controller;

import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.UserResponse;
import com.jiralite.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "관리자 전용 API. ADMIN 권한이 필요하다.")
public class AdminUserController {
    private final UserService userService;

    @Operation(
            summary = "전체 사용자 목록 조회",
            description = """
                    가입된 모든 사용자를 id 순으로 반환한다.
                    비밀번호 해시는 조회하지 않으며 응답에도 포함되지 않는다.
                    정렬 고정 외에 Pagination은 아직 없다.
                    """
    )
    @GetMapping("/users")
    public ApiResponse<List<UserResponse>> findAll() {
        return ApiResponse.success(userService.findAll());
    }

}
