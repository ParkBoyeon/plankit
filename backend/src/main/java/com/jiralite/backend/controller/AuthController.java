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

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "회원가입 / 로그인 / 토큰 갱신 / 로그아웃")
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
                    내려가며 Path=/api/auth로 스코프가 제한된다. JS로는 읽을 수 없다.
                    브라우저 개발자 도구의 Application > Cookies에서 확인한다.

                    자격 증명이 틀리면 401을 반환하며 이때는 쿠키도 내려가지 않는다.
                    """
    )
    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@RequestBody @Valid LoginRequest loginRequest,
                                            HttpServletResponse httpServletResponse) {
        TokenResult tokenResult = userService.login(loginRequest);

        addRefreshTokenCookie(httpServletResponse, tokenResult.refreshToken());

        return ApiResponse.success(TokenResponse.of(tokenResult.accessToken()));
    }

    private void addRefreshTokenCookie(HttpServletResponse httpServletResponse, String rawToken) {
        ResponseCookie responseCookie = refreshTokenCookie(rawToken, authProperties.refreshTokenExpiration());
        httpServletResponse.addHeader(HttpHeaders.SET_COOKIE, responseCookie.toString());
    }

    @Operation(
            summary = "Access Token 갱신 (회전 + 재사용 탐지)",
            description = """
                    HttpOnly 쿠키로 받은 Refresh Token으로 새 Access Token을 발급받는다.
                    요청 body는 없으며 Authorization 헤더도 보지 않는다. 인증 수단은 쿠키뿐이다.
                    만료된 Access Token을 가진 상태에서 호출하는 것이 정상 경로이므로
                    이 엔드포인트는 Security 체인에서 permitAll이며, 인증 판정은 핸들러가 직접 한다.

                    성공하면 새 Access Token이 응답 body의 data.accessToken으로 내려간다. 로그인 응답과
                    같은 형태(TokenResponse)이며, 만료로 401을 받은 요청을 이 토큰으로 다시 보내면 된다.

                    쿠키는 Path=/api/auth로 스코프가 제한되어 있어 브라우저는 /api/auth 하위 경로에만 싣는다.
                    일반 API(/api/projects 등)에는 실리지 않는다.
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

                    새 Access Token은 요청을 받은 시점을 기준으로 다시 계산된다. 같은 사용자가 같은 초에
                    발급받으면 sub/iat/exp가 모두 같아 토큰 문자열까지 동일해진다 — JWT의 시각 클레임이
                    초 단위이기 때문이며 정상이다. 갱신 여부는 문자열 비교가 아니라 동작으로 판단한다.

                    재사용 탐지(Reuse Detection): 이미 회전된 Refresh Token이 다시 오면 탈취로 보고
                    그 family에서 아직 살아 있는 토큰을 전부 무효화한다. 따라서 옛 쿠키를 한 번 내민
                    순간 현재 쿠키도 함께 죽고, 정상적으로 쓰던 쪽도 다음 갱신에서 401을 받는다.
                    이것은 의도된 동작이다 — 탈취자와 정당한 사용자를 구분할 방법이 없으므로 둘 다 끊고
                    재로그인을 요구한다. 재로그인은 막히지 않으며 새 family가 발급된다.

                    무효화되는 것은 그 family뿐이고 계정이 잠기지는 않는다. 정상 회전으로 이미 소진된
                    토큰에는 폐기 표시를 남기지 않는다 — 소진(used)과 무효화(revoked)는 서로 다른 사건이라
                    기록을 섞지 않는다.

                    다만 실패 다섯 가지가 모두 탐지 대상은 아니다. 조회 시점에 이미 사용된 토큰만
                    재사용으로 보고, 조회 직후의 동시 갱신 경합에서 밀린 경우는 무효화하지 않는다.
                    후자는 탭을 여러 개 열어둔 정상 사용자에게서 흔히 발생하며, 무효화하면 그 사용자가
                    아무 잘못 없이 로그아웃된다. 폐기됨 / 해시 불일치 / 만료도 무효화하지 않는다.

                    로그아웃한 뒤에는 그 family가 무효화되어 있으므로, 로그아웃 전에 복사해 둔 쿠키로
                    호출해도 401이다. 로그아웃은 POST /api/auth/logout을 본다.
                    """
    )
    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(@CookieValue(value = REFRESH_TOKEN_COOKIE, required = false) String refreshToken,
                                     HttpServletResponse httpServletResponse) {

        TokenResult tokenResult = userService.reissue(refreshToken);
        addRefreshTokenCookie(httpServletResponse, tokenResult.refreshToken());

        return ApiResponse.success(TokenResponse.of(tokenResult.accessToken()));
    }

    @Operation(
            summary = "로그아웃",
            description = """
                    HttpOnly 쿠키로 받은 Refresh Token의 family를 서버에서 무효화하고, 브라우저의 쿠키를
                    삭제한다(같은 이름·Path의 쿠키를 Max-Age=0으로 덮어쓴다). 요청 body는 없다.

                    인증 수단은 쿠키뿐이며 Authorization 헤더는 보지 않는다. Access Token이 만료된 상태에서도
                    로그아웃할 수 있어야 하므로 이 엔드포인트는 Security 체인에서 permitAll이다.
                    만료되었거나 잘못된 Access Token을 헤더에 실어 보내도 거절되지 않는다.

                    무효화 단위는 토큰 하나가 아니라 family(로그인 1회)다. 다른 탭에서 방금 갱신이 일어나
                    내민 쿠키가 이미 회전된 옛 토큰이어도, 그 family에서 살아 있는 토큰이 함께 무효화된다.
                    다른 기기의 로그인(다른 family)에는 영향이 없다.

                    항상 200이다 — 로그아웃은 멱등하다. 쿠키 없음 / 알 수 없는 토큰 / 이미 무효화됨 /
                    이미 사용됨 / 만료 모두 200이며, 삭제 쿠키도 매번 내려간다. 목표는 "이 세션이 살아 있지
                    않은 상태"이고 그 상태는 이미 달성되었기 때문이다. 어느 경우였는지는 서버 로그에만 남는다.
                    옛 토큰으로 온 로그아웃은 재사용 탐지(탈취 경보)로 취급하지 않는다.

                    DB 장애 등으로 무효화 자체가 실패하면 500이며, 이때는 쿠키를 삭제하지 않는다.
                    같은 쿠키로 다시 시도할 수 있게 하기 위해서다.

                    이미 발급된 Access Token은 만료(최대 30분)까지 유효하다. 무상태 검증의 대가이며,
                    프론트는 로그아웃 시 메모리의 Access Token을 함께 버려야 한다.

                    Swagger UI에서는 쿠키가 자동으로 실리므로 로그인 후 그대로 호출하면 된다.
                    refreshToken 입력칸은 비워 둔다.
                    """
    )
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@CookieValue(value = REFRESH_TOKEN_COOKIE, required = false) String refreshToken,
                                    HttpServletResponse httpServletResponse) {
        userService.logout(refreshToken);

        ResponseCookie expired = refreshTokenCookie("", Duration.ZERO);
        httpServletResponse.addHeader(HttpHeaders.SET_COOKIE, expired.toString());

        return ApiResponse.success(null);
    }

    private ResponseCookie refreshTokenCookie(String value, Duration maxAge) {
        ResponseCookie responseCookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE, value)
                .httpOnly(true)
                .secure(authProperties.cookie().secure())
                .path("/api/auth")
                .maxAge(maxAge)
                .sameSite("Lax")
                .build();

        return responseCookie;
    }
}

