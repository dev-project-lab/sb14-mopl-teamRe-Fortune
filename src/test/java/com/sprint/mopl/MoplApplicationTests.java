package com.sprint.mopl;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.sprint.mopl.config.PostgresTestConfig;

@SpringBootTest
@Import(PostgresTestConfig.class)
class MoplApplicationTests {

    @Test
    void contextLoads() {
    }

}
