package com.jiralite.backend.controller;

import com.jiralite.backend.config.AuthProperties;
import com.jiralite.backend.dto.*;
import com.jiralite.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "회원가입 / 로그인")
public class AuthController {
    private static final String REFRESH_TOKEN_COOKIE = "refreshToken";
    private final UserService userService;
    private final AuthProperties authProperties;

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

    @Operation(
            summary = "로그인",
            description = """
                    로그인 ID와 비밀번호를 검증하고 토큰을 두 개 발급한다.

                    Access Token은 응답 body의 data.accessToken으로 내려간다.
                    Refresh Token은 응답 body에 나타나지 않는다 — HttpOnly 쿠키(Set-Cookie 헤더)로만
                    내려가며 Path=/api/auth/refresh로 스코프가 제한된다. JS로는 읽을 수 없다.
                    브라우저 개발자 도구의 Application > Cookies에서 확인한다.

                    자격 증명이 틀리면 401을 반환하며 이때는 쿠키도 내려가지 않는다.
                    """
    )
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@RequestBody @Valid LoginRequest loginRequest,
                                            HttpServletResponse httpServletResponse) {
        LoginResult loginResult = userService.login(loginRequest);
        ResponseCookie responseCookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE, loginResult.refreshToken())
                        .httpOnly(true)
                        .secure(authProperties.cookie().secure())
                        .path("/api/auth/refresh")
                        .maxAge(authProperties.refreshTokenExpiration())
                        .sameSite("Lax")
                        .build();
        httpServletResponse.addHeader(HttpHeaders.SET_COOKIE, responseCookie.toString());

        return ApiResponse.success(LoginResponse.of(loginResult.accessToken()));
    }
}
