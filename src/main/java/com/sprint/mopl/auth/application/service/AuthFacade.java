package com.sprint.mopl.auth.application.service;

import java.util.Optional;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.auth.application.dto.TokenPair;
import com.sprint.mopl.common.dto.TokenSubject;

/**
 * Auth 유스케이스의 진입점.
 * AuthService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class AuthFacade {

    private final AuthService authService;

    public TokenPair signIn(TokenSubject tokenSubject) {
        return authService.signIn(tokenSubject);
    }

    public Optional<TokenSubject> authenticate(String accessToken) {
        return authService.authenticate(accessToken);
    }

    public void signOut(String refreshToken) {
        authService.signOut(refreshToken);
    }
}
