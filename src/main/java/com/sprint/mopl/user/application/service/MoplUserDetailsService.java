package com.sprint.mopl.user.application.service;

import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.application.dto.MoplUserDetails;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.mapper.UserMapper;
import com.sprint.mopl.user.domain.User;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MoplUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    public @NonNull UserDetails loadUserByUsername(@NonNull String username) {
        User user = userRepository.findByEmail(username)
            .orElseThrow(() -> new UsernameNotFoundException("사용자를 찾을 수 없습니다."));

        UserDto userDto = userMapper.toDto(user, user.getProfileImageKey()); // TODO: Storage Port 연계

        return new MoplUserDetails(userDto, user.getPasswordHash());
    }
}
