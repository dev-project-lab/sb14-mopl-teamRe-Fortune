package com.sprint.mopl.config;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * 테스트용 PostgreSQL·Redis 컨테이너 설정.
 *
 * <p>DB가 필요한 테스트에서 {@code @Import}로 가져와 사용한다. 실행하려면 Docker가 켜져 있어야 한다.
 *
 * <pre>{@code
 * @SpringBootTest
 * @Import(PostgresTestConfig.class)
 * class ExampleTest {
 *
 *     @Test
 *     void contextLoads() {
 *     }
 * }
 * }</pre>
 */
@TestConfiguration(proxyBeanMethods = false) // @Bean 간 직접 호출 없이 독립적인 테스트 빈만 등록하므로 프록시(CGLIB) 생성을 생략해 테스트 초기화 속도를 높이기 위해
public class PostgresTestConfig {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:15");
    }

    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
        return new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);
    }
}
