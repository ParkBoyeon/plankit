package com.jiralite.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jiralite.backend.dto.ApiResponse;
import com.jiralite.backend.dto.ErrorResponse;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class JwtAccessDeniedHandler implements AccessDeniedHandler {
    private final ObjectMapper objectMapper;

    public JwtAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException, ServletException {
        ApiResponse<Void> body = ApiResponse.error(
                ErrorResponse.of("FORBIDDEN", "권한이 없습니다.")
        );

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");

        log.warn("Forbidden: {} {}", request.getMethod(), request.getRequestURI());

        objectMapper.writeValue(response.getWriter(), body);
    }
}