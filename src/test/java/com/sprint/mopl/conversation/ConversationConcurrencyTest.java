package com.sprint.mopl.conversation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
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
import org.springframework.jdbc.core.JdbcTemplate;

import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.conversation.ConversationIntegrationTest.TestUsers;
import com.sprint.mopl.conversation.application.dto.ConversationCreateCommand;
import com.sprint.mopl.conversation.application.service.ConversationFacade;

@SpringBootTest
@Import({PostgresTestConfig.class, TestUsers.class})
class ConversationConcurrencyTest {

    @Autowired
    private ConversationFacade facade;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TestUsers users;

    @Test
    @Timeout(45)
    @DisplayName("두 회원이 서로 동시에 만들어도 둘 다 성공하고 매번 같은 방에 두 명만 참여한다")
    void concurrentCreationInOppositeDirections() throws Exception {
        for (int round = 0; round < 10; round++) {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            String forward = first + ":" + second;
            String reverse = second + ":" + first;
            try {
                users.insert(first, "민지");
                users.insert(second, "지훈");
                List<UUID> results = createTogether(first, second);
                assertThat(results).hasSize(2);

                List<UUID> rooms = jdbc.queryForList("SELECT id FROM conversations WHERE pair_key IN (?, ?)",
                    UUID.class, forward, reverse);
                assertThat(rooms).containsExactly(results.get(0));
                assertThat(results).containsOnly(rooms.get(0));
                assertThat(jdbc.queryForList("SELECT user_id FROM user_conversations WHERE conversation_id = ?",
                    UUID.class, rooms.get(0))).containsExactlyInAnyOrder(first, second);
            } finally {
                // 참여자는 방을 지울 때 ON DELETE CASCADE로 함께 삭제된다.
                jdbc.update("DELETE FROM conversations WHERE pair_key IN (?, ?)", forward, reverse);
                jdbc.update("DELETE FROM users WHERE id IN (?, ?)", first, second);
            }
        }
    }

    private List<UUID> createTogether(UUID first, UUID second) throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Callable<UUID>> requests = List.of(
                () -> createAfterBarrier(start, first, second),
                () -> createAfterBarrier(start, second, first));
            List<UUID> successes = new ArrayList<>();
            for (Future<UUID> result : pool.invokeAll(requests, 5, TimeUnit.SECONDS)) {
                successes.add(result.get());
            }
            return successes;
        } finally {
            pool.shutdownNow();
            assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }
    }

    private UUID createAfterBarrier(CyclicBarrier start, UUID userId, UUID otherId) throws Exception {
        start.await(3, TimeUnit.SECONDS);
        return facade.create(new ConversationCreateCommand(userId, otherId)).id();
    }
}
