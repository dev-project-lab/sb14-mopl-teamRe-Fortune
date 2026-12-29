package com.sprint.mopl.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.sprint.mopl.common.dto.ContentType;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.content.adapter.out.persistence.ContentRepository;
import com.sprint.mopl.content.application.dto.ContentCreateCommand;
import com.sprint.mopl.content.application.dto.ContentDto;
import com.sprint.mopl.content.application.dto.ContentUpdateCommand;
import com.sprint.mopl.content.application.service.ContentService;

/**
 * 두 요청이 각자 커밋해야 하므로 테스트에 @Transactional 을 붙이지 않고, 만든 콘텐츠를 직접 지운다.
 */
@SpringBootTest
@Import(PostgresTestConfig.class)
class ContentUpdateConcurrencyTest {

    @Autowired
    private ContentService contentService;

    @Autowired
    private ContentRepository contentRepository;

    @Test
    @Timeout(45)
    @DisplayName("두 요청이 태그를 동시에 바꿔도 섞이지 않고 한 요청의 태그만 남는다")
    void concurrentUpdatesDoNotMixTags() throws Exception {
        for (int round = 0; round < 10; round++) {
            assertThat(updateTogether(List.of("액션"), List.of("모험"))).isIn(List.of("액션"), List.of("모험"));
        }
    }

    @Test
    @Timeout(45)
    @DisplayName("같은 태그로 동시에 수정해도 두 요청이 모두 성공한다")
    void concurrentUpdatesWithSameTagSucceed() throws Exception {
        for (int round = 0; round < 10; round++) {
            assertThat(updateTogether(List.of("액션"), List.of("액션"))).containsExactly("액션");
        }
    }

    // 두 요청을 동시에 보내고 마지막에 남은 태그를 돌려준다. 한 요청이라도 실패하면 예외를 던진다
    private List<String> updateTogether(List<String> firstTags, List<String> secondTags) throws Exception {
        UUID contentId = contentService.create(
            new ContentCreateCommand(ContentType.MOVIE, "제목", "설명", List.of("원래 태그")), null).id();
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Callable<ContentDto>> requests = List.of(
                () -> updateAfterBarrier(start, contentId, firstTags),
                () -> updateAfterBarrier(start, contentId, secondTags));
            for (Future<ContentDto> result : pool.invokeAll(requests, 5, TimeUnit.SECONDS)) {
                result.get();
            }
            return contentService.find(contentId).tags();
        } finally {
            pool.shutdownNow();
            assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
            contentRepository.deleteById(contentId); // 태그는 ON DELETE CASCADE 로 함께 삭제된다
        }
    }

    private ContentDto updateAfterBarrier(CyclicBarrier start, UUID contentId, List<String> tags) throws Exception {
        start.await(3, TimeUnit.SECONDS);
        return contentService.update(contentId, new ContentUpdateCommand("제목", "설명", tags), null);
    }
}
