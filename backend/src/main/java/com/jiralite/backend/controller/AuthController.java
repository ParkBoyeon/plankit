package com.jiralite.backend.controller;

import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.SignupRequest;
import com.jiralite.backend.dto.SignupResponse;
import com.jiralite.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "회원가입 / 로그인")
public class AuthController {
    private final UserService userService;

    @Operation(
            summary = "회원가입",
            description = """
                    loginId / password / name으로 계정을 만든다. email은 선택 항목이다.
                    loginId는 소문자로 정규화되며 중복이면 409를 반환한다.
                    검증에 실패하면 400과 함께 실패한 필드 목록이 내려간다.
                    """
    )
    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SignupResponse> signup(@RequestBody @Valid SignupRequest signupRequest) {
        return ApiResponse.success(userService.signup(signupRequest));
    }
}
