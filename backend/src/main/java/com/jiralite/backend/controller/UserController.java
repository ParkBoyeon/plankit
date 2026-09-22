package com.jiralite.backend.controller;

import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.UserResponse;
import com.jiralite.backend.security.AuthUser;
import com.jiralite.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "User", description = "인증된 사용자 자신의 정보")
public class UserController {
    private final UserService userService;

    @Operation(
            summary = "내 정보",
            description = """
                    Access Token 의 사용자 정보를 반환한다(id / loginId / email / name / role / createdAt).
                    토큰에는 id 만 들어 있고 role 은 매 요청 DB 에서 읽으므로, 화면은 이 API 로 아이디와 권한을 확인한다.
                    role 이 바뀌면 재로그인 없이 다음 호출부터 반영된다. 토큰이 없거나 유효하지 않으면 401.
                    """
    )
    @GetMapping("/me")
    public ApiResponse<UserResponse> me(@AuthenticationPrincipal AuthUser user) {
        return ApiResponse.success(userService.findMe(user.id()));
    }
}
