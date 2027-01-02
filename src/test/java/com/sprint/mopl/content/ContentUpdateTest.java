package com.sprint.mopl.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import com.sprint.mopl.common.dto.ContentType;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.content.adapter.out.persistence.ContentRepository;
import com.sprint.mopl.content.adapter.out.persistence.ContentTagRepository;
import com.sprint.mopl.content.domain.Content;
import com.sprint.mopl.content.domain.ContentTag;

@SpringBootTest(properties = "mopl.image.local-dir=build/test-images")
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@Transactional
@WithMockUser(roles = "ADMIN")
class ContentUpdateTest {

    private static final String OLD_KEY = "contents/old.png";
    private static final byte[] IMAGE = {4, 5, 6};

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ContentTagRepository contentTagRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MockMvc mockMvc;

    private UUID contentId;

    @BeforeEach
    void setUp() {
        Content content = contentRepository.save(
            Content.create(ContentType.MOVIE, "원래 제목", "원래 설명", OLD_KEY));
        contentTagRepository.saveAll(
            List.of(ContentTag.create(content, "SF"), ContentTag.create(content, "우주")));
        contentId = content.getId();
        flushAndClear();
    }

    @Test
    @DisplayName("썸네일 없이 수정하면 제목, 설명, 태그만 바뀌고 기존 썸네일은 유지된다")
    void updateWithoutThumbnail() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/contents/{contentId}", contentId)
                .file(request("새 제목"))
                .with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("새 제목"))
            .andExpect(jsonPath("$.thumbnailUrl").value("/images/" + OLD_KEY))
            .andExpect(jsonPath("$.tags.length()").value(2));

        flushAndClear();
        Content content = contentRepository.findById(contentId).orElseThrow();
        assertThat(content.getTitle()).isEqualTo("새 제목");
        assertThat(content.getDescription()).isEqualTo("새 설명");
        assertThat(content.getThumbnailKey()).isEqualTo(OLD_KEY);
        assertThat(findTagNames()).containsExactly("SF", "드라마");
    }

    @Test
    @DisplayName("새 썸네일을 보내면 이미지를 저장하고 썸네일을 바꾼다")
    void updateWithThumbnail() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/contents/{contentId}", contentId)
                .file(request("새 제목"))
                .file(new MockMultipartFile("thumbnail", "new.png", MediaType.IMAGE_PNG_VALUE, IMAGE))
                .with(csrf()))
            .andExpect(status().isOk());

        flushAndClear();
        String key = contentRepository.findById(contentId).orElseThrow().getThumbnailKey();
        assertThat(key).isNotEqualTo(OLD_KEY);
        assertThat(Files.readAllBytes(Path.of("build/test-images", key))).isEqualTo(IMAGE);
    }

    @Test
    @DisplayName("수정할 제목이 비어 있으면 바꾸지 않고 400을 응답한다")
    void updateFailsWhenTitleIsBlank() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/contents/{contentId}", contentId)
                .file(request(" "))
                .with(csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details.title").value("제목은 필수입니다."));

        flushAndClear();
        assertThat(contentRepository.findById(contentId).orElseThrow().getTitle()).isEqualTo("원래 제목");
        assertThat(findTagNames()).containsExactly("SF", "우주");
    }

    @Test
    @DisplayName("없는 콘텐츠를 수정하면 404를 응답한다")
    void updateNotFound() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/contents/{contentId}", UUID.randomUUID())
                .file(request("새 제목"))
                .with(csrf()))
            .andExpect(status().isNotFound());
    }

    private List<String> findTagNames() {
        return contentTagRepository.findAllByContentIdInOrderByIdAsc(List.of(contentId)).stream()
            .map(ContentTag::getTagName)
            .toList();
    }

    // 메모리에 남은 Entity 가 아니라 DB 에 저장된 값을 확인하기 위해 비운다
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private MockMultipartFile request(String title) {
        String json = """
            {"title": "%s", "description": "새 설명", "tags": ["SF", "드라마", "SF"]}
            """.formatted(title);
        return new MockMultipartFile("request", "", MediaType.APPLICATION_JSON_VALUE,
            json.getBytes(StandardCharsets.UTF_8));
    }
}
