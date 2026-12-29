package com.sprint.mopl.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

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

        RestClient.create("http://localhost:" + port).post()
            .uri("/api/contents")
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
