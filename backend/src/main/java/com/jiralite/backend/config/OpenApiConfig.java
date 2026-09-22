package com.jiralite.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Jira Lite API")
                        .description("""
                                Jira Lite REST API 문서

                                보호된 API를 호출하려면 먼저 POST /api/auth/login으로 로그인한 뒤
                                응답의 data.accessToken을 우측 상단 Authorize에 붙여넣는다.
                                Bearer 접두사는 Swagger UI가 붙이므로 토큰 값만 넣는다.

                                Refresh Token은 Authorize와 무관하다. HttpOnly 쿠키로 내려가
                                브라우저가 /api/auth/refresh에만 자동으로 싣는다.
                                """)
                        .version("v0.0.1"))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("로그인 응답의 data.accessToken 값")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }
}
