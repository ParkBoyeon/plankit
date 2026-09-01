package com.jiralite.backend.security;

import com.jiralite.backend.service.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenProvider jwtTokenProvider;
    private static final String BEARER_PREFIX = "Bearer ";
    private final UserService userService;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider, UserService userService) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userService = userService;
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

                AuthUser authUser = userService.findAuthUser(Long.valueOf(claims.getSubject()));
                if (authUser == null) {
                    log.debug("JWT user not found: sub={}", claims.getSubject());
                } else {
                    log.debug("JWT authUser: userRole={}", authUser.role());
                    var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + authUser.role().name()));
                    var authentication = new UsernamePasswordAuthenticationToken(authUser, null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                }

            } catch (JwtException | IllegalArgumentException e) {
                log.debug("JWT invalid: {}", e.getClass().getSimpleName());
            }
        }


        filterChain.doFilter(request, response);


    }
}
