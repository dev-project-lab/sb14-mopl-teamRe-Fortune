package com.sprint.mopl.auth.adapter.in.security;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.sprint.mopl.auth.application.service.AuthFacade;
import com.sprint.mopl.common.dto.TokenSubject;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private AuthFacade authFacade;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockFilterChain chain = new MockFilterChain();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("인증에 성공하면 신원과 권한을 SecurityContext 에 담고 다음 필터로 넘긴다")
    void validToken() throws Exception {
        TokenSubject subject = new TokenSubject("user@example.com", "USER", UUID.randomUUID(), "session");
        given(authFacade.authenticate("token")).willReturn(Optional.of(subject));
        request.addHeader("Authorization", "Bearer token");

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.getPrincipal()).isEqualTo(subject);
        assertThat(authentication.getAuthorities())
            .extracting(GrantedAuthority::getAuthority)
            .containsExactly("ROLE_USER");
        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    @DisplayName("인증에 실패해도 SecurityContext 를 비운 채 다음 필터로 넘긴다")
    void invalidToken() throws Exception {
        given(authFacade.authenticate("token")).willReturn(Optional.empty());
        request.addHeader("Authorization", "Bearer token");

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isSameAs(request);
    }

    @Test
    @DisplayName("Bearer 토큰이 없으면 인증을 시도하지 않고 다음 필터로 넘긴다")
    void noToken() throws Exception {
        request.addHeader("Authorization", "Basic abc");

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        then(authFacade).shouldHaveNoInteractions();
        assertThat(chain.getRequest()).isSameAs(request);
    }
}
