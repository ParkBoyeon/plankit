package com.jiralite.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private final ObjectMapper objectMapper;

    public JwtAuthenticationEntryPoint(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");


        ApiResponse<Void> body = ApiResponse.error(
                ErrorResponse.of("UNAUTHORIZED", "인증이 필요합니다.")
        );

        objectMapper.writeValue(response.getWriter(), body);

        log.warn("Unauthorized: {} {}", request.getMethod(), request.getRequestURI());

    }

}
