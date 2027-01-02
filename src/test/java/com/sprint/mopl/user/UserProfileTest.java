package com.sprint.mopl.user;

import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.domain.User;

@SpringBootTest(properties = "mopl.image.local-dir=build/test-images")
@AutoConfigureMockMvc
@Import(PostgresTestConfig.class)
@Transactional
class UserProfileTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MockMvc mockMvc;

    private UUID userId;

    @BeforeEach
    void setUp() {
        User user = User.create("원래이름", "profile@example.com", "hash");
        user.updateProfileKey("profiles/old.png");
        userId = userRepository.saveAndFlush(user).getId();
    }

    @Test
    @DisplayName("회원 ID로 조회하면 프로필을 응답한다")
    void find() throws Exception {
        mockMvc.perform(get("/api/users/{userId}", userId).with(loginAs(userId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.profileImageUrl").value("/images/profiles/old.png"));
    }

    @Test
    @DisplayName("없는 회원을 조회하면 404를 응답한다")
    void findNotFound() throws Exception {
        mockMvc.perform(get("/api/users/{userId}", UUID.randomUUID()).with(loginAs(userId)))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("이름만 보내면 이름만 바뀌고 이미지는 그대로다")
    void updateNameOnly() throws Exception {
        mockMvc.perform(patchProfile("새이름", userId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("새이름"))
            .andExpect(jsonPath("$.profileImageUrl").value("/images/profiles/old.png"));
    }

    @Test
    @DisplayName("이미지를 보내면 profileImageUrl 이 바뀐다")
    void updateImage() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
                .file(request("새이름"))
                .file(new MockMultipartFile("image", "new.png", MediaType.IMAGE_PNG_VALUE, new byte[] {1, 2}))
                .with(loginAs(userId)).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.profileImageUrl").value(not("/images/profiles/old.png")));
    }

    @Test
    @DisplayName("이름이 2자보다 짧으면 400을 응답한다")
    void shortName() throws Exception {
        mockMvc.perform(patchProfile("a", userId))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("이름이 공백이면 400을 응답한다")
    void blankName() throws Exception {
        mockMvc.perform(patchProfile("  ", userId))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("다른 회원의 프로필을 수정하면 403을 응답한다")
    void otherUser() throws Exception {
        mockMvc.perform(patchProfile("새이름", UUID.randomUUID()))
            .andExpect(status().isForbidden());
    }

    private RequestBuilder patchProfile(String name, UUID principalId) {
        return multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
            .file(request(name))
            .with(loginAs(principalId)).with(csrf());
    }

    private MockMultipartFile request(String name) {
        return new MockMultipartFile("request", "", MediaType.APPLICATION_JSON_VALUE,
            ("{\"name\":\"" + name + "\"}").getBytes(StandardCharsets.UTF_8));
    }

    private RequestPostProcessor loginAs(UUID id) {
        TokenSubject principal = new TokenSubject("profile@example.com", "USER", id, "session");
        return authentication(new UsernamePasswordAuthenticationToken(
            principal, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }
}
