package com.sprint.mopl.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import com.sprint.mopl.auth.adapter.out.persistence.AuthSessionJpaRepository;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserRole;

/**
 * 관리자의 회원 목록 조회 API 테스트.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
class UserListApiTest {

    private static final String PASSWORD = "password1";

    private final String token = UUID.randomUUID().toString().substring(0, 8);
    private final List<UUID> createdUserIds = new ArrayList<>();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthSessionJpaRepository authSessionRepository;

    private String adminToken;
    private String userToken;
    private User alpha;
    private User bravo;
    private User charlie;

    @BeforeEach
    void setUp() throws Exception {
        // 관리자와 일반 회원의 이메일에는 token 을 넣지 않아 검색 결과에서 빠진다
        adminToken = signIn(create(UUID.randomUUID().toString(), UserRole.ADMIN, false));
        userToken = signIn(create(UUID.randomUUID().toString(), UserRole.USER, false));
        alpha = create("a-" + token, UserRole.USER, false);
        bravo = create("b-" + token, UserRole.USER, true);
        charlie = create("c-" + token, UserRole.ADMIN, false);
    }

    @AfterEach
    void deleteCreatedData() {
        createdUserIds.forEach(userId -> authSessionRepository.findByUserId(userId)
            .ifPresent(authSessionRepository::delete));
        userRepository.deleteAllById(createdUserIds);
    }

    @Test
    @DisplayName("nextCursor 와 nextIdAfter 로 마지막 페이지까지 이어서 조회한다")
    void readsNextPage() throws Exception {
        String first = list(adminToken, query())
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(2))
            .andExpect(jsonPath("$.data[0].id").value(alpha.getId().toString()))
            .andExpect(jsonPath("$.data[1].id").value(bravo.getId().toString()))
            .andExpect(jsonPath("$.hasNext").value(true))
            .andExpect(jsonPath("$.totalCount").value(3))
            .andExpect(jsonPath("$.sortBy").value("email"))
            .andExpect(jsonPath("$.sortDirection").value("ASCENDING"))
            .andReturn().getResponse().getContentAsString();

        Map<String, String> next = query();
        next.put("cursor", JsonPath.read(first, "$.nextCursor"));
        next.put("idAfter", JsonPath.read(first, "$.nextIdAfter"));

        list(adminToken, next)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].id").value(charlie.getId().toString()))
            .andExpect(jsonPath("$.hasNext").value(false))
            .andExpect(jsonPath("$.nextCursor").isEmpty())
            .andExpect(jsonPath("$.nextIdAfter").isEmpty())
            .andExpect(jsonPath("$.totalCount").value(3));
    }

    @Test
    @DisplayName("roleEqual 과 isLocked 를 함께 넣으면 모두 맞는 회원만 나온다")
    void filters() throws Exception {
        Map<String, String> query = query();
        query.put("roleEqual", "USER");
        query.put("isLocked", "true");

        list(adminToken, query)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(1))
            .andExpect(jsonPath("$.data[0].id").value(bravo.getId().toString()))
            .andExpect(jsonPath("$.totalCount").value(1));
    }

    @ParameterizedTest
    @CsvSource({
        "name, ASCENDING", "name, DESCENDING", "email, DESCENDING", "createdAt, ASCENDING",
        "createdAt, DESCENDING", "isLocked, ASCENDING", "isLocked, DESCENDING",
        "role, ASCENDING", "role, DESCENDING"
    })
    @DisplayName("모든 정렬 기준과 방향으로 다음 페이지를 조회할 수 있다")
    void everySortReadsNextPage(String sortBy, String direction) throws Exception {
        Map<String, String> query = query();
        query.put("sortBy", sortBy);
        query.put("sortDirection", direction);
        String first = list(adminToken, query).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        query.put("cursor", JsonPath.read(first, "$.nextCursor"));
        query.put("idAfter", JsonPath.read(first, "$.nextIdAfter"));
        String second = list(adminToken, query).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        List<String> ids = new ArrayList<>(JsonPath.<List<String>>read(first, "$.data[*].id"));
        ids.addAll(JsonPath.read(second, "$.data[*].id"));
        assertThat(ids).containsExactlyInAnyOrder(
            alpha.getId().toString(), bravo.getId().toString(), charlie.getId().toString());
    }

    @Test
    @DisplayName("응답에 비밀번호가 없다")
    void doesNotExposePassword() throws Exception {
        String body = list(adminToken, query()).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContainIgnoringCase("password");
    }

    @Test
    @DisplayName("로그인하지 않으면 401, 관리자가 아니면 403을 응답한다")
    void onlyAdminCanRead() throws Exception {
        mockMvc.perform(get("/api/users").param("limit", "2")
                .param("sortBy", "email").param("sortDirection", "ASCENDING"))
            .andExpect(status().isUnauthorized());
        list(userToken, query()).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"limit", "sortBy", "sortDirection"})
    @DisplayName("필수 조건이 빠지면 400을 응답한다")
    void missingRequiredFails(String name) throws Exception {
        Map<String, String> query = query();
        query.remove(name);

        list(adminToken, query).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({"limit, 0", "sortBy, password", "sortDirection, UP", "roleEqual, MANAGER"})
    @DisplayName("잘못된 조회 조건이면 400을 응답한다")
    void invalidValueFails(String name, String value) throws Exception {
        Map<String, String> query = query();
        query.put(name, value);

        list(adminToken, query).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({"createdAt, yesterday", "isLocked, abc", "isLocked, TRUE"})
    @DisplayName("커서 형식이 틀리면 400과 함께 받은 커서와 정렬 기준을 응답한다")
    void invalidCursorFails(String sortBy, String cursor) throws Exception {
        Map<String, String> query = query();
        query.put("sortBy", sortBy);
        query.put("cursor", cursor);
        query.put("idAfter", alpha.getId().toString());

        list(adminToken, query)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.exceptionName").value("USER_INVALID_CURSOR"))
            .andExpect(jsonPath("$.details.cursor").value(cursor))
            .andExpect(jsonPath("$.details.sortBy").value(sortBy));
    }

    private Map<String, String> query() {
        return new HashMap<>(Map.of(
            "emailLike", token, "limit", "2", "sortBy", "email", "sortDirection", "ASCENDING"));
    }

    private ResultActions list(String accessToken, Map<String, String> query) throws Exception {
        var request = get("/api/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
        query.forEach(request::param);
        return mockMvc.perform(request);
    }

    private User create(String emailName, UserRole role, boolean locked) {
        User user = User.create("회원", emailName + "@example.com", passwordEncoder.encode(PASSWORD), role);
        user.changeLocked(locked);
        User saved = userRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return saved;
    }

    private String signIn(User user) throws Exception {
        String body = mockMvc.perform(post("/api/auth/sign-in")
                .with(csrf())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", user.getEmail())
                .param("password", PASSWORD))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }
}
