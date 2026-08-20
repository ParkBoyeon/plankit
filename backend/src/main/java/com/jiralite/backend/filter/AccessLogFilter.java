package com.jiralite.backend.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class AccessLogFilter extends OncePerRequestFilter {

    // Swagger UI는 페이지 한 번에 정적 리소스를 십수 건 요청한다.
    // 액세스 로그에 섞이면 정작 확인하려는 API 요청이 묻힌다.
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/swagger-ui")
                || uri.startsWith("/api-docs");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String method = request.getMethod();
        String uri = request.getRequestURI();

        log.info("--> {} {}", method, uri);

        long start = System.nanoTime();

        try {
            filterChain.doFilter(request, response);
        } finally {
            long end = System.nanoTime();
            long time = (end - start) / 1_000_000;
            int status = response.getStatus();
            log.info("<-- {} {} {} ({}ms) ", method, uri, status, time);
        }



    }
}
