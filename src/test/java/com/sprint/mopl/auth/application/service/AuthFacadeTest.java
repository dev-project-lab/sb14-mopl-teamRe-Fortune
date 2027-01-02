package com.sprint.mopl.auth.application.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sprint.mopl.auth.application.dto.JwtDto;
import com.sprint.mopl.auth.application.dto.ReissueResult;
import com.sprint.mopl.auth.application.dto.ReissuedTokens;
import com.sprint.mopl.auth.application.dto.TokenPair;
import com.sprint.mopl.auth.application.mapper.AuthMapper;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.port.in.UserReader;

@ExtendWith(MockitoExtension.class)
class AuthFacadeTest {

    @Mock
    private AuthService authService;

    @Mock
    private UserReader userReader;

    @Mock
    private AuthMapper authMapper;

    @InjectMocks
    private AuthFacade authFacade;

    @Test
    @DisplayName("재발급한 액세스 토큰에 회원 정보를 붙이고 리프레시 토큰은 따로 돌려준다")
    void reissueToken() {
        UUID userId = UUID.randomUUID();
        UserDto user = mock(UserDto.class);
        JwtDto jwtDto = new JwtDto(user, "access");
        given(authService.reissueAccessToken("old"))
            .willReturn(new ReissuedTokens(userId, new TokenPair("access", "refresh")));
        given(userReader.getUserById(userId)).willReturn(user);
        given(authMapper.toDto(user, "access")).willReturn(jwtDto);

        ReissueResult result = authFacade.reissueToken("old");

        assertThat(result).isEqualTo(new ReissueResult(jwtDto, "refresh"));
    }
}
