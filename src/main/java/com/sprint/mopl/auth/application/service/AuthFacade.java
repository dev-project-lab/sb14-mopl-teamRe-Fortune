package com.sprint.mopl.auth.application.service;

import java.util.Optional;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.auth.application.dto.JwtDto;
import com.sprint.mopl.auth.application.dto.ReissueResult;
import com.sprint.mopl.auth.application.dto.ReissuedTokens;
import com.sprint.mopl.auth.application.dto.TokenPair;
import com.sprint.mopl.auth.application.mapper.AuthMapper;
import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.port.in.UserReader;

/**
 * Auth 유스케이스의 진입점.
 * AuthService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class AuthFacade {

    private final AuthService authService;
    private final UserReader userReader;
    private final AuthMapper authMapper;

    public TokenPair signIn(TokenSubject tokenSubject) {
        return authService.signIn(tokenSubject);
    }

    public Optional<TokenSubject> authenticate(String accessToken) {
        return authService.authenticate(accessToken);
    }

    public void signOut(String refreshToken) {
        authService.signOut(refreshToken);
    }

    @Transactional
    public ReissueResult reissueToken(String refreshToken) {
        ReissuedTokens reissuedTokens = authService.reissueAccessToken(refreshToken);
        UserDto userDto = userReader.getUserById(reissuedTokens.userId());
        JwtDto jwtDto = authMapper.toDto(userDto, reissuedTokens.tokenPair().accessToken());

        return new ReissueResult(jwtDto, reissuedTokens.tokenPair().refreshToken());
    }
}
