package com.sprint.mopl.user.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.BDDMockito.given;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.mapper.UserMapper;
import com.sprint.mopl.user.domain.User;

@ExtendWith(MockitoExtension.class)
class MoplUserDetailsServiceTest {

    private static final String EMAIL = "user@example.com";

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private MoplUserDetailsService userDetailsService;

    @Test
    @DisplayName("회원의 비밀번호 해시, 권한, 잠금 여부를 담아 돌려준다")
    void loadUser() {
        User user = User.create("회원", EMAIL, "hash");
        given(userRepository.findByEmail(EMAIL)).willReturn(Optional.of(user));
        given(userMapper.toDto(user, null))
            .willReturn(new UserDto(UUID.randomUUID(), EMAIL, "회원", null, "USER", true, Instant.now()));

        UserDetails details = userDetailsService.loadUserByUsername(EMAIL);

        assertThat(details.getUsername()).isEqualTo(EMAIL);
        assertThat(details.getPassword()).isEqualTo("hash");
        assertThat(details.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_USER");
        assertThat(details.isAccountNonLocked()).isFalse();
    }

    @Test
    @DisplayName("없는 이메일이면 UsernameNotFoundException이 난다")
    void unknownEmail() {
        given(userRepository.findByEmail(EMAIL)).willReturn(Optional.empty());

        assertThatExceptionOfType(UsernameNotFoundException.class)
            .isThrownBy(() -> userDetailsService.loadUserByUsername(EMAIL));
    }
}
