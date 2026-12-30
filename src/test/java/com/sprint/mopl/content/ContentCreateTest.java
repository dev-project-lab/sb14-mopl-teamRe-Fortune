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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
class ContentCreateTest {

    private static final byte[] IMAGE = {1, 2, 3};

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ContentTagRepository contentTagRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("콘텐츠를 만들면 썸네일과 중복을 뺀 태그가 저장되고 201을 응답한다")
    void create() throws Exception {
        long before = contentRepository.count();

        mockMvc.perform(multipart("/api/contents")
                .file(request("인터스텔라"))
                .file(thumbnail(MediaType.IMAGE_PNG_VALUE))
                .with(csrf()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.type").value("movie"))
            .andExpect(jsonPath("$.title").value("인터스텔라"))
            .andExpect(jsonPath("$.tags.length()").value(2));

        assertThat(contentRepository.count()).isEqualTo(before + 1);
        Content content = findByTitle("인터스텔라");
        assertThat(Files.readAllBytes(Path.of("build/test-images", content.getThumbnailKey()))).isEqualTo(IMAGE);
        assertThat(contentTagRepository.findAllByContentIdInOrderByIdAsc(List.of(content.getId())))
            .extracting(ContentTag::getTagName)
            .containsExactly("SF", "우주");
    }

    @Test
    @DisplayName("썸네일이 없어도 콘텐츠를 만들 수 있다")
    void createWithoutThumbnail() throws Exception {
        mockMvc.perform(multipart("/api/contents").file(request("썸네일 없음"))
                .with(csrf()))
            .andExpect(status().isCreated());

        assertThat(findByTitle("썸네일 없음").getThumbnailKey()).isNull();
    }

    @Test
    @DisplayName("제목이 비어 있으면 저장하지 않고 400을 응답한다")
    void createFailsWhenTitleIsBlank() throws Exception {
        long before = contentRepository.count();

        mockMvc.perform(multipart("/api/contents").file(request(" "))
                .with(csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.details.title").value("제목은 필수입니다."));

        assertThat(contentRepository.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("지원하지 않는 이미지 형식이면 저장하지 않고 400을 응답한다")
    void createFailsWhenImageTypeIsUnsupported() throws Exception {
        long before = contentRepository.count();

        mockMvc.perform(multipart("/api/contents")
                .file(request("인터스텔라"))
                .file(thumbnail(MediaType.TEXT_PLAIN_VALUE))
                .with(csrf()))
            .andExpect(status().isBadRequest());

        assertThat(contentRepository.count()).isEqualTo(before);
    }

    private Content findByTitle(String title) {
        return contentRepository.findAll().stream()
            .filter(content -> title.equals(content.getTitle()))
            .findFirst()
            .orElseThrow();
    }

    private MockMultipartFile request(String title) {
        String json = """
            {"type": "movie", "title": "%s", "description": "설명", "tags": ["SF", "우주", "SF"]}
            """.formatted(title);
        return new MockMultipartFile("request", "", MediaType.APPLICATION_JSON_VALUE,
            json.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile thumbnail(String mimeType) {
        return new MockMultipartFile("thumbnail", "poster.png", mimeType, IMAGE);
    }
}
