package com.jiralite.backend.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@ConfigurationProperties(prefix = "auth")
@Validated
public record AuthProperties(
        @NotNull
        Duration refreshTokenExpiration,
        @Valid
        @NotNull
        Cookie cookie
) {
    public record Cookie(
            @NotNull
            Boolean secure
    ) {}
}

