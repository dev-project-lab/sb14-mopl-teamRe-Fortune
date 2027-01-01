package com.sprint.mopl.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;

import com.sprint.mopl.common.pagination.SortDirection;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserRole;
import com.sprint.mopl.user.domain.UserSortBy;

/**
 * 회원 목록의 QueryDSL 조회 테스트. 다른 테스트의 데이터와 섞이지 않도록 이메일에 고유한 값을 넣어 검색한다.
 */
@SpringBootTest
@Import(PostgresTestConfig.class)
@Transactional
class UserQueryRepositoryTest {

    private final String token = UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private List<User> users;

    @BeforeEach
    void setUp() {
        users = new ArrayList<>();
        users.add(save("bravo", "e", UserRole.USER, false));
        users.add(save("alpha", "d", UserRole.ADMIN, true));
        users.add(save("bravo", "c", UserRole.USER, true));
        users.add(save("charlie", "b", UserRole.ADMIN, false));
        users.add(save("bravo", "a", UserRole.USER, false));
        reload();
    }

    @ParameterizedTest
    @EnumSource(UserSortBy.class)
    @DisplayName("오름차순으로 끝까지 넘기면 빠지거나 겹치지 않고 정렬 순서대로 나온다")
    void pagesAscending(UserSortBy sortBy) {
        assertThat(readAll(sortBy, SortDirection.ASCENDING))
            .containsExactlyElementsOf(expected(sortBy));
    }

    @ParameterizedTest
    @EnumSource(UserSortBy.class)
    @DisplayName("내림차순으로 끝까지 넘기면 빠지거나 겹치지 않고 정렬 순서대로 나온다")
    void pagesDescending(UserSortBy sortBy) {
        List<UUID> expected = new ArrayList<>(expected(sortBy));
        Collections.reverse(expected);

        assertThat(readAll(sortBy, SortDirection.DESCENDING))
            .containsExactlyElementsOf(expected);
    }

    @Test
    @DisplayName("정렬 값이 같은 회원의 가입 순서가 id 순서와 달라도 빠지거나 겹치지 않는다")
    void pagesWhenCreatedAtOrderDiffersFromIdOrder() {
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        for (int i = 0; i < users.size(); i++) {
            // 나중에 만든(id 가 큰) 회원일수록 가입 시각이 이르게
            jdbcTemplate.update("update users set created_at = ? where id = ?",
                Timestamp.from(base.minusSeconds(i)), users.get(i).getId());
        }
        reload();

        assertThat(readAll(UserSortBy.NAME, SortDirection.ASCENDING))
            .containsExactlyElementsOf(expected(UserSortBy.NAME));
    }

    @Test
    @DisplayName("limit 보다 한 개 더 조회한다")
    void fetchesOneMoreThanLimit() {
        assertThat(search(token, null, null, null, null, 2)).hasSize(3);
    }

    @Test
    @DisplayName("이메일, 권한, 잠금 상태를 함께 넣으면 모두 맞는 회원만 나온다")
    void filtersByAllConditions() {
        assertThat(search(token, null, null, false, UserRole.USER, 10))
            .extracting(User::getId)
            .containsExactlyInAnyOrder(users.get(0).getId(), users.get(4).getId());
    }

    @Test
    @DisplayName("이메일 검색은 대소문자를 구분하지 않는다")
    void keywordIgnoresCase() {
        assertThat(search(token.toUpperCase(), null, null, null, null, 10)).hasSize(5);
    }

    @Test
    @DisplayName("이메일 검색어는 이름에만 들어 있는 회원을 찾지 않는다")
    void keywordDoesNotMatchName() {
        userRepository.saveAndFlush(
            User.create("n" + token, UUID.randomUUID() + "@example.com", "hash"));

        assertThat(search(token, null, null, null, null, 10)).hasSize(5);
    }

    @Test
    @DisplayName("전체 개수는 커서를 빼고 검색 조건만으로 센다")
    void countIgnoresCursor() {
        User last = users.get(3);

        Long count = userRepository.countByCondition(token, last.getName(), last.getId(), false, null);

        assertThat(count).isEqualTo(3);
    }

    private User save(String name, String prefix, UserRole role, boolean locked) {
        User user = User.create(name, prefix + "-" + token + "@example.com", "hash", role);
        user.changeLocked(locked);
        return userRepository.saveAndFlush(user);
    }

    // DB 에 저장된 값(시각 정밀도 등)을 다시 읽는다
    private void reload() {
        entityManager.flush();
        entityManager.clear();
        users = new ArrayList<>(users.stream()
            .map(user -> userRepository.findById(user.getId()).orElseThrow())
            .toList());
    }

    private List<User> search(String keyword, String cursor, UUID idAfter, Boolean locked, UserRole role, int limit) {
        return userRepository.searchUsers(
            keyword, cursor, idAfter, locked, role, limit, SortDirection.ASCENDING, UserSortBy.EMAIL);
    }

    // 2개씩 끝까지 넘겨 읽는다. 겹쳐서 끝나지 않는 경우를 막으려고 횟수를 제한한다
    private List<UUID> readAll(UserSortBy sortBy, SortDirection direction) {
        List<UUID> ids = new ArrayList<>();
        String cursor = null;
        UUID idAfter = null;
        for (int page = 0; page < 10; page++) {
            List<User> rows = userRepository.searchUsers(
                token, cursor, idAfter, null, null, 2, direction, sortBy);
            rows.stream().limit(2).forEach(user -> ids.add(user.getId()));
            if (rows.size() <= 2) {
                break;
            }
            cursor = sortBy.extractCursor(rows.get(1));
            idAfter = rows.get(1).getId();
        }
        return ids;
    }

    // 정렬 값이 같으면 id 순서 (UUID 는 문자열 순서가 PostgreSQL 의 순서와 같다)
    private List<UUID> expected(UserSortBy sortBy) {
        Function<User, String> value = sortBy::extractCursor;
        return users.stream()
            .sorted(Comparator.comparing(value).thenComparing(user -> user.getId().toString()))
            .map(User::getId)
            .toList();
    }
}
