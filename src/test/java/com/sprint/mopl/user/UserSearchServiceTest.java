package com.sprint.mopl.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.common.pagination.CursorResponse;
import com.sprint.mopl.common.pagination.SortDirection;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.dto.UserSearchCommand;
import com.sprint.mopl.user.application.mapper.UserMapper;
import com.sprint.mopl.user.application.service.UserService;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserErrorCode;
import com.sprint.mopl.user.domain.UserRole;
import com.sprint.mopl.user.domain.UserSortBy;

@ExtendWith(MockitoExtension.class)
class UserSearchServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("limit 보다 많이 조회되면 limit 명만 DTO 로 바꾸고 마지막 회원으로 다음 커서를 만든다")
    void findUsersWithNextPage() {
        User first = user("a@example.com");
        User second = user("b@example.com");
        UserDto firstDto = dto(first);
        UserDto secondDto = dto(second);
        given(userRepository.searchUsers(
            null, null, null, null, null, 2, SortDirection.ASCENDING, UserSortBy.EMAIL))
            .willReturn(List.of(first, second, user("c@example.com")));
        given(userRepository.countByCondition(null, null, null, null, null)).willReturn(3L);
        given(userMapper.toDto(first, null)).willReturn(firstDto);
        given(userMapper.toDto(second, null)).willReturn(secondDto);

        CursorResponse<UserDto> response = userService.findUsers(command(null, "email"));

        assertThat(response.data()).containsExactly(firstDto, secondDto);
        assertThat(response.hasNext()).isTrue();
        assertThat(response.lastSortValue()).isEqualTo("b@example.com");
        assertThat(response.lastId()).isEqualTo(second.getId());
        assertThat(response.totalCount()).isEqualTo(3);
        assertThat(response.sortBy()).isEqualTo("email");
    }

    @Test
    @DisplayName("권한 조건이 있으면 UserRole 로 바꿔 조회한다")
    void findUsersWithRole() {
        given(userRepository.searchUsers(
            null, null, null, null, UserRole.ADMIN, 2, SortDirection.ASCENDING, UserSortBy.NAME))
            .willReturn(List.of());
        given(userRepository.countByCondition(null, null, null, null, UserRole.ADMIN)).willReturn(0L);

        CursorResponse<UserDto> response = userService.findUsers(command("ADMIN", "name"));

        assertThat(response.data()).isEmpty();
        assertThat(response.hasNext()).isFalse();
        assertThat(response.lastSortValue()).isNull();
    }

    @Test
    @DisplayName("없는 정렬 기준이면 조회하지 않고 예외가 난다")
    void unknownSortFails() {
        assertFails(command(null, "password"), UserErrorCode.USER_INVALID_SORT);
    }

    @Test
    @DisplayName("없는 권한이면 조회하지 않고 예외가 난다")
    void unknownRoleFails() {
        assertFails(command("MANAGER", "name"), UserErrorCode.USER_INVALID_ROLE);
    }

    private void assertFails(UserSearchCommand command, UserErrorCode errorCode) {
        assertThatThrownBy(() -> userService.findUsers(command))
            .isInstanceOfSatisfying(MoplException.class, exception ->
                assertThat(exception.getErrorCode()).isEqualTo(errorCode));

        verifyNoInteractions(userRepository);
    }

    private UserSearchCommand command(String role, String sortBy) {
        return UserSearchCommand.of(
            UUID.randomUUID(), null, role, null, null, null, 2, SortDirection.ASCENDING, sortBy);
    }

    private User user(String email) {
        User user = User.create("회원", email, "hash");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    private UserDto dto(User user) {
        return new UserDto(user.getId(), user.getEmail(), user.getName(), null, "USER", false, Instant.now());
    }
}
