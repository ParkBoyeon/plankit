package com.jiralite.backend.config;

import com.jiralite.backend.security.JwtAuthenticationFilter;
import com.jiralite.backend.security.JwtTokenProvider;
import com.jiralite.backend.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;


@EnableWebSecurity
@Configuration
public class SecurityConfig {
    private final AuthenticationEntryPoint authenticationEntryPoint;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserService userService;
    private final AccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(AuthenticationEntryPoint authenticationEntryPoint,
                          JwtTokenProvider jwtTokenProvider,
                          UserService userService,
                          AccessDeniedHandler accessDeniedHandler) {
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.jwtTokenProvider = jwtTokenProvider;
        this.userService = userService;
        this.accessDeniedHandler = accessDeniedHandler;
    }


    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .cors(Customizer.withDefaults())
                // CSRF disable (2026-09-02 재판단, 2026-09-22 로그아웃 추가로 재판단).
                // 로그인이 Refresh Token을 HttpOnly 쿠키로 내리면서 "쿠키를 쓰지 않으므로
                // CSRF 표적이 아니다"는 기존 근거는 깨졌다. 그럼에도 disable을 유지하는 근거:
                //   1. 쿠키가 실리는 경로는 Path=/api/auth 하위뿐이다. 쿠키를 읽는 핸들러는
                //      refresh와 logout 둘이며, login/signup은 쿠키를 읽지 않아 표적이 아니다.
                //      다른 모든 API는 여전히 Authorization 헤더로만 인증한다.
                //   2. SameSite=Lax가 크로스사이트 POST에 쿠키를 실지 않는다.
                //      (Lax는 GET 최상위 이동에는 쿠키를 싣는다. 쿠키를 읽는 핸들러는 POST만 둔다.)
                //   3. refresh: 강제로 불려도 새 Access Token은 응답 body로 나가고 CORS가
                //      다른 Origin의 응답 읽기를 막는다. 강제 회전 정도가 피해의 상한이다.
                //   4. logout: 응답을 읽을 필요가 없어 3번이 성립하지 않는다. 남는 위험은
                //      같은 사이트의 다른 Origin(서브도메인 등)에서 오는 요청이며, 피해 상한은
                //      강제 로그아웃이다. 이 잔여 위험은 수용한다. 같은 사이트를 신뢰할 수 없는
                //      환경이 되면 Origin 헤더 확인이나 커스텀 헤더 요구를 검토한다.
                .csrf(csrf -> csrf.disable())
                .formLogin(formLogin -> formLogin.disable())
                .httpBasic(httpBasic -> httpBasic.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new JwtAuthenticationFilter(jwtTokenProvider, userService), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/auth/signup").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
                        .requestMatchers("/swagger-ui.html").permitAll()
                        .requestMatchers("/swagger-ui/**").permitAll()
                        .requestMatchers("/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .build();
    }


    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173"));

        config.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
        ));


        config.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type"
        ));

        config.setExposedHeaders(List.of(
                "X-Request-Id"
        ));

        config.setAllowCredentials(true);

        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }


}
