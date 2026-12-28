package com.sprint.mopl.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.sprint.mopl.common.dto.ContentSummary;
import com.sprint.mopl.common.dto.ContentType;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.common.storage.ImageStorage;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.content.adapter.out.persistence.ContentRepository;
import com.sprint.mopl.content.adapter.out.persistence.ContentTagRepository;
import com.sprint.mopl.content.application.port.in.ContentReader;
import com.sprint.mopl.content.domain.Content;
import com.sprint.mopl.content.domain.ContentErrorCode;
import com.sprint.mopl.content.domain.ContentTag;

@SpringBootTest(properties = "mopl.image.local-dir=build/test-images")
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@Transactional
class ContentReaderTest {

    @Autowired
    private ContentReader contentReader;
    @Autowired
    private ContentRepository contentRepository;
    @Autowired
    private ContentTagRepository contentTagRepository;
    @Autowired
    private ImageStorage imageStorage;
    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("요약에 태그와 썸네일 주소가 함께 담긴다")
    void getSummary() {
        UUID id = save("contents/a.png", "SF", "드라마");

        ContentSummary summary = contentReader.getSummary(id);

        assertThat(summary.type()).isEqualTo(ContentType.TV_SERIES);
        assertThat(summary.thumbnailUrl()).isEqualTo("/images/contents/a.png");
        assertThat(summary.tags()).containsExactly("SF", "드라마");
    }

    @Test
    @DisplayName("없는 콘텐츠를 한 개 조회하면 CONTENT_NOT_FOUND 예외가 난다")
    void getSummaryNotFound() {
        assertThatThrownBy(() -> contentReader.getSummary(UUID.randomUUID()))
            .isInstanceOf(MoplException.class)
            .extracting("errorCode")
            .isEqualTo(ContentErrorCode.CONTENT_NOT_FOUND);
    }

    @Test
    @DisplayName("여러 개를 조회하면 없는 콘텐츠는 빠지고 태그가 섞이지 않는다")
    void getSummaries() {
        UUID first = save(null, "SF");
        UUID second = save(null);

        Map<UUID, ContentSummary> summaries = contentReader.getSummaries(Set.of(first, second, UUID.randomUUID()));

        assertThat(summaries).containsOnlyKeys(first, second);
        assertThat(summaries.get(first).tags()).containsExactly("SF");
        assertThat(summaries.get(second).tags()).isEmpty();
        assertThat(summaries.get(second).thumbnailUrl()).isNull();
    }

    @Test
    @DisplayName("올린 이미지는 주소로 열리고 지우면 파일이 사라진다")
    void localImage() throws Exception {
        String key = "contents/test.png";
        imageStorage.upload(key, new byte[] {1, 2, 3}, "image/png");
        mockMvc.perform(get(imageStorage.toUrl(key))).andExpect(status().isOk()).andExpect(content().bytes(new byte[] {1, 2, 3}));

        imageStorage.delete(key);
        assertThat(Path.of("build/test-images", key)).doesNotExist();
    }

    private UUID save(String thumbnailKey, String... tags) {
        Content content = contentRepository.save(Content.create(ContentType.TV_SERIES, "제목", "설명", thumbnailKey));
        contentTagRepository.saveAll(List.of(tags).stream().map(tag -> ContentTag.create(content, tag)).toList());
        contentTagRepository.flush();
        return content.getId();
    }
}
