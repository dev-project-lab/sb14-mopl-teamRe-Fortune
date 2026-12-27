package com.sprint.mopl.contract;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import com.sprint.mopl.config.PostgresTestConfig;

@SpringBootTest
@Import(PostgresTestConfig.class)
class ApiContractTest {

    @Autowired
    private WebApplicationContext context;

    @Test
    @DisplayName("만든 API는 공식 명세와 주소, 필드 이름, 타입, 성공 상태 코드가 같다")
    void implementedApisMatchContract() throws Exception {
        String apiDocs = MockMvcBuilders.webAppContextSetup(context).build()
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode actual = JsonMapper.shared().readTree(apiDocs);

        assertThat(actual.has("paths")).as("springdoc 이 만든 명세").isTrue();
        assertThat(ApiContract.compare(ApiContract.load(), actual))
            .as("공식 명세와 다른 곳")
            .isEmpty();
    }
}
