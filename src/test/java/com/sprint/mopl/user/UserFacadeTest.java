package com.sprint.mopl.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.config.PostgresTestConfig;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.service.UserFacade;
import com.sprint.mopl.user.domain.UserErrorCode;

@SpringBootTest
@Import(PostgresTestConfig.class)
class UserFacadeTest {

    private final String email = UUID.randomUUID() + "@example.com";

    @Autowired
    private UserFacade userFacade;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @AfterEach
    void deleteCreatedUser() {
        userRepository.findAll().stream()
            .filter(user -> email.equals(user.getEmail()))
            .forEach(userRepository::delete);
    }

    @Test
    @DisplayName("가입하면 권한은 USER이고 비밀번호는 해시로 저장된다")
    void signupStoresUserWithHashedPassword() {
        UserDto user = userFacade.signup(new UserCreateCommand("회원", email, "password1"));

        String passwordHash = userRepository.findById(user.id()).orElseThrow().getPasswordHash();

        assertThat(user.role()).isEqualTo("USER");
        assertThat(passwordHash).isNotEqualTo("password1");
        assertThat(passwordEncoder.matches("password1", passwordHash)).isTrue();
    }

    @Test
    @DisplayName("같은 이메일로 동시에 가입하면 하나만 성공하고 나머지는 이메일 중복 예외가 난다")
    void concurrentSignupWithSameEmailSucceedsOnlyOnce() throws Exception {
        int requestCount = 5;
        UserCreateCommand command = new UserCreateCommand("회원", email, "password1");
        Callable<UserDto> signup = () -> userFacade.signup(command);

        ExecutorService executor = Executors.newFixedThreadPool(requestCount);
        List<Future<UserDto>> results;
        try {
            results = executor.invokeAll(Collections.nCopies(requestCount, signup));
        } finally {
            executor.shutdown();
        }

        int successCount = 0;
        List<Throwable> failures = new ArrayList<>();
        for (Future<UserDto> result : results) {
            try {
                result.get();
                successCount++;
            } catch (ExecutionException exception) {
                failures.add(exception.getCause());
            }
        }

        assertThat(successCount).isEqualTo(1);
        assertThat(failures)
            .hasSize(requestCount - 1)
            .allSatisfy(failure -> assertThat(failure)
                .isInstanceOfSatisfying(MoplException.class, moplException ->
                    assertThat(moplException.getErrorCode())
                        .isEqualTo(UserErrorCode.USER_EMAIL_ALREADY_EXISTS)));
    }
}
