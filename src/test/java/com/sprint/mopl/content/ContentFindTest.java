package com.sprint.mopl.content;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
@WithMockUser
public class ContentFindTest {

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ContentTagRepository contentTagRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("콘텐츠 ID로 조회하면 태그와 썸네일 주소를 함께 응답한다")
    void find() throws Exception {
        Content content = contentRepository.save(
            Content.create(ContentType.TV_SERIES, "제목", "설명", "contents/a.png"));
        contentTagRepository.saveAllAndFlush(
            List.of(ContentTag.create(content, "SF"), ContentTag.create(content, "드라마")));

        mockMvc.perform(get("/api/contents/{contentId}", content.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.type").value("tvSeries"))
            .andExpect(jsonPath("$.thumbnailUrl").value("/images/contents/a.png"))
            .andExpect(jsonPath("$.tags[0]").value("SF"));
    }

    @Test
    @DisplayName("없는 콘텐츠를 조회하면 404를 응답한다")
    void findNotFound() throws Exception {
        mockMvc.perform(get("/api/contents/{contentId}", UUID.randomUUID()))
            .andExpect(status().isNotFound());
    }
}
