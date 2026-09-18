package com.jiralite.backend.controller;

import com.jiralite.backend.config.AuthProperties;
import com.jiralite.backend.dto.*;
import com.jiralite.backend.service.RefreshTokenService;
import com.jiralite.backend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
    private final RefreshTokenService refreshTokenService;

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

        addRefreshTokenCookie(httpServletResponse, loginResult.refreshToken());

        return ApiResponse.success(LoginResponse.of(loginResult.accessToken()));
    }

    private void addRefreshTokenCookie(HttpServletResponse httpServletResponse, String rawToken) {
        ResponseCookie responseCookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE, rawToken)
                .httpOnly(true)
                .secure(authProperties.cookie().secure())
                .path("/api/auth/refresh")
                .maxAge(authProperties.refreshTokenExpiration())
                .sameSite("Lax")
                .build();
        httpServletResponse.addHeader(HttpHeaders.SET_COOKIE, responseCookie.toString());
    }

    @Operation(
            summary = "Access Token 갱신 (3-3-B: Refresh Token 회전까지 구현됨 — 아직 Access Token은 발급하지 않는다)",
            description = """
                    HttpOnly 쿠키로 받은 Refresh Token으로 새 Access Token을 발급받는다.
                    요청 body는 없으며 Authorization 헤더도 보지 않는다. 인증 수단은 쿠키뿐이다.
                    만료된 Access Token을 가진 상태에서 호출하는 것이 정상 경로이므로
                    이 엔드포인트는 Security 체인에서 permitAll이며, 인증 판정은 핸들러가 직접 한다.

                    쿠키는 Path=/api/auth/refresh로 스코프가 제한되어 있어 브라우저는 이 경로에만 싣는다.
                    Swagger UI에서는 쿠키가 자동으로 실리므로 로그인 후 그대로 호출하면 된다.
                    refreshToken 입력칸은 비워 둔다 — 브라우저가 JS의 Cookie 헤더 설정을 막으므로
                    값을 넣어도 전송되지 않는다.

                    실패는 전부 401 / INVALID_REFRESH_TOKEN 하나로 합친다 — 쿠키 없음 / 해시 불일치 /
                    폐기됨 / 이미 사용됨 / 만료 다섯 가지가 같은 응답이다. 400이 아닌 이유는 "쿠키가 없다"가
                    형식 오류가 아니라 인증 실패이기 때문이고, 다섯을 구분하지 않는 이유는 구분해 응답하면
                    "존재하지만 만료된 토큰"임을 알려주게 되기 때문이다. 구분은 서버 로그에만 남긴다.

                    회전(Rotation): 성공하면 받은 Refresh Token은 사용됨으로 표시되고(일회용),
                    같은 family의 새 Refresh Token이 Set-Cookie로 내려가 기존 쿠키를 덮어쓴다.
                    따라서 연속으로 호출해도 매번 200이며 쿠키 값은 매번 바뀐다.
                    이미 회전된 옛 쿠키로 호출하면 401이다. 무효화와 새 토큰 발급은 한 트랜잭션이라
                    중간에 실패하면 둘 다 되돌려지고 기존 쿠키가 그대로 유효하다.

                    현재 구현 범위(3-3-B): 성공해도 data는 null이며 새 Access Token은 아직 발급하지 않는다.
                    새 Access Token 발급은 3-3-C에서 추가되며 그때 이 문서도 갱신한다.
                    옛 쿠키 재사용 시 family 전체를 무효화하는 재사용 탐지는 아직 없다(4단계).
                    """
    )
    @PostMapping("/refresh")
    public ApiResponse<Void> refresh(@CookieValue(value = REFRESH_TOKEN_COOKIE, required = false) String refreshToken,
                                     HttpServletResponse httpServletResponse) {

        String rawToken = refreshTokenService.rotate(refreshToken);

        addRefreshTokenCookie(httpServletResponse, rawToken);

        return ApiResponse.success(null);

    }
}

