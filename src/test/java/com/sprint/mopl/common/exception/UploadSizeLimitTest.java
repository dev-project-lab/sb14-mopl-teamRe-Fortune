package com.sprint.mopl.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.*;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import com.sprint.mopl.auth.application.service.AuthFacade;
import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.config.PostgresTestConfig;

/**
 * MockMvc 는 업로드 크기를 검사하지 않으므로 실제 서버를 띄워 확인한다.
 * 큰 파일을 보내지 않도록 제한을 1KB 로 낮춘다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "spring.servlet.multipart.max-file-size=1KB")
@Import(PostgresTestConfig.class)
class UploadSizeLimitTest {

    @LocalServerPort
    private int port;

    // 실제 서버로 요청하므로 @WithMockUser 대신 토큰 확인 결과를 지정한다
    @MockitoBean
    private AuthFacade authFacade;

    @Test
    @DisplayName("업로드한 파일이 크기 제한을 넘으면 413을 응답한다")
    void uploadFailsWhenFileIsTooLarge() {
        MultiValueMap<String, Resource> parts = new LinkedMultiValueMap<>();
        parts.add("thumbnail", new ByteArrayResource(new byte[2048]) {
            @Override
            public String getFilename() {
                return "poster.png";
            }
        });

        given(authFacade.authenticate("test-token")).willReturn(Optional.of(
            new TokenSubject("admin@example.com", "ADMIN", UUID.randomUUID(), "session")));

        RestClient.create("http://localhost:" + port).post()
            .uri("/api/contents")
            .header(HttpHeaders.AUTHORIZATION, "Bearer test-token")
            .header(HttpHeaders.COOKIE, "XSRF-TOKEN=test-csrf")
            .header("X-XSRF-TOKEN", "test-csrf")
            .contentType(MediaType.MULTIPART_FORM_DATA)
            .body(parts)
            .exchange((request, response) -> {
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONTENT_TOO_LARGE);
                assertThat(new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8))
                    .contains("MaxUploadSizeExceededException", "파일 크기는 10MB 이하여야 합니다.");
                return null;
            });
    }
}
