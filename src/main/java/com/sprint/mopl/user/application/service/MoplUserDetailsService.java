package com.sprint.mopl.user.application.service;

import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.user.adapter.out.persistence.UserRepository;
import com.sprint.mopl.user.domain.User;
import com.sprint.mopl.user.domain.UserErrorCode;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MoplUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(@NonNull String username) {
        User user = userRepository.findByEmail(username)
            .orElseThrow(() -> new MoplException(UserErrorCode.USER_NOT_FOUND));

        return org.springframework.security.core.userdetails.User
            .withUsername(user.getEmail())
            .password(user.getPasswordHash())
            .roles(user.getRole().name())
            .accountLocked(user.isLocked())
            .build();
    }
}
