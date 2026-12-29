package com.sprint.mopl.user.application.service;

import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.application.dto.MoplUserDetails;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.mapper.UserMapper;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserErrorCode;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MoplUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    public @NonNull UserDetails loadUserByUsername(@NonNull String username) {
        User user = userRepository.findByEmail(username)
            .orElseThrow(() -> new MoplException(UserErrorCode.USER_NOT_FOUND));

        UserDto userDto = userMapper.toDto(user, user.getProfileImageKey()); // TODO: Storage Port 연계

        return new MoplUserDetails(userDto, user.getPasswordHash());
    }
}
