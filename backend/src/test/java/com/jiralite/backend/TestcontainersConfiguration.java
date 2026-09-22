package com.jiralite.backend;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * 테스트용 PostgreSQL. @ServiceConnection 이 컨테이너의 접속 정보로 datasource 설정을 덮어쓴다.
 * 개발 DB(localhost:5434)와 버전을 맞춘다(16). Flyway 가 V1 부터 전부 적용한다.
 *
 * 같은 설정을 쓰는 테스트 클래스들은 Spring 테스트 컨텍스트 캐시로 컨테이너 하나를 공유한다.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));
    }
}
