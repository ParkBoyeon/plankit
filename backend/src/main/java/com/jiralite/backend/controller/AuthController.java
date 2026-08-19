package com.jiralite.backend.controller;

import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.SignupRequest;
import com.jiralite.backend.dto.SignupResponse;
import com.jiralite.backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserService userService;

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SignupResponse> signup(@RequestBody @Valid SignupRequest signupRequest) {
        return ApiResponse.success(userService.signup(signupRequest));
    }
}
