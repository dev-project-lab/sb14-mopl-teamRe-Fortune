package com.sprint.mopl.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.sql.SQLException;

import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.application.dto.UserCreateCommand;
import com.sprint.mopl.user.application.mapper.UserMapper;
import com.sprint.mopl.user.application.service.UserService;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserErrorCode;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private final UserCreateCommand command =
        new UserCreateCommand("회원", "user@example.com", "password1");

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("이미 가입한 이메일이면 저장하지 않고 이메일 중복 예외가 난다")
    void createFailsWhenEmailExists() {
        given(userRepository.existsByEmail(command.email())).willReturn(true);

        assertThatThrownBy(() -> userService.create(command))
            .isInstanceOfSatisfying(MoplException.class, exception ->
                assertThat(exception.getErrorCode())
                    .isEqualTo(UserErrorCode.USER_EMAIL_ALREADY_EXISTS));

        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    @DisplayName("저장할 때 이메일 UNIQUE 제약에 걸리면 이메일 중복 예외로 바꾼다")
    void createConvertsEmailConstraintViolation() {
        ConstraintViolationException cause = new ConstraintViolationException(
            "duplicate", new SQLException(), User.EMAIL_UNIQUE_CONSTRAINT);
        given(passwordEncoder.encode(command.password())).willReturn("encoded");
        given(userRepository.saveAndFlush(any(User.class)))
            .willThrow(new DataIntegrityViolationException("duplicate", cause));

        assertThatThrownBy(() -> userService.create(command))
            .isInstanceOfSatisfying(MoplException.class, exception ->
                assertThat(exception.getErrorCode())
                    .isEqualTo(UserErrorCode.USER_EMAIL_ALREADY_EXISTS));
    }
}
