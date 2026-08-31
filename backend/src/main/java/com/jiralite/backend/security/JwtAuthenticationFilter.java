package com.jiralite.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenProvider jwtTokenProvider;
    private static final String BEARER_PREFIX = "Bearer ";

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        // 대소문자 구분(bearer는 거절)
        if (header == null || !header.startsWith(BEARER_PREFIX)){
            return null;
        }

        String token = header.substring(BEARER_PREFIX.length());
        return token.isBlank() ? null : token;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String token = resolveToken(request);

        log.debug("JWT filter: {} {} (token: {})", request.getMethod(), request.getRequestURI(), token != null);

        if (token != null){
            try {
                Claims claims = jwtTokenProvider.parseClaimsToken(token);
                log.debug("JWT parsed: sub={}", claims.getSubject());
            } catch (JwtException e) {
                log.debug("JWT invalid: {}", e.getClass().getSimpleName());
            }
        }


        filterChain.doFilter(request, response);


    }
}
