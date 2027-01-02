package com.sprint.mopl.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    // 모든 HTTP 메서드 허용 (Swagger, 정적 리소스, 모니터링, OAuth2)
    private static final String[] PUBLIC_URLS = {
        "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**",
        "/", "/index.html", "/assets/**", "/favicon.svg",
        "/actuator/health", "/actuator/info", "/actuator/prometheus",
        "/oauth2/**", "/login/oauth2/**"
    };

    // GET 요청 허용 (CSRF 토큰 발급, 업로드 이미지)
    private static final String[] PUBLIC_GET_URLS = {
        "/api/auth/csrf-token",
        "/images/**" // <img> 태그는 Authorization 헤더를 보내지 않는다
    };

    // POST 요청 허용 (회원가입, 로그인, 토큰 재발급, 비밀번호 재설정)
    private static final String[] PUBLIC_POST_URLS = {
        "/api/users",
        "/api/auth/sign-in",
        "/api/auth/refresh",
        "/api/auth/reset-password"
    };

    // 관리자만 GET 요청 허용 (회원 목록 조회)
    private static final String[] ADMIN_GET_URLS = {
        "/api/users"
    };

    // 관리자만 PATCH 요청 허용 (회원 권한 변경, 계정 잠금)
    private static final String[] ADMIN_PATCH_URLS = {
        "/api/users/*/role",
        "/api/users/*/locked",
    };

    private final AuthenticationSuccessHandler loginSuccessHandler;
    private final AuthenticationFailureHandler loginFailureHandler;
    private final OncePerRequestFilter jwtAuthenticationFilter;
    private final AuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final AccessDeniedHandler jwtAccessDeniedHandler;
    private final LogoutHandler logoutHandler;
    private final CsrfTokenRepository csrfTokenRepository;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        http
            .csrf(csrf -> csrf
                .spa()
                .csrfTokenRepository(csrfTokenRepository)
                .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
            .formLogin(form -> form
                .loginProcessingUrl("/api/auth/sign-in")
                .successHandler(loginSuccessHandler)
                .failureHandler(loginFailureHandler)
            )
            .logout(logout -> logout
                .logoutUrl("/api/auth/sign-out")
                .addLogoutHandler(logoutHandler)
                .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT))
            )
            .httpBasic(AbstractHttpConfigurer::disable) // Basic 인증 미사용 (매 요청마다 아이디/비밀번호 전송 방식)
            .authorizeHttpRequests(auth -> auth
                // 처음에 로그인 검사를 통과한 비동기 요청(SSE)을 서버가 다시 넘길 때다. 로그인 정보가 없어 막으면 연결이 끊길 때마다 ERROR 가 남는다
                .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
                .requestMatchers(PUBLIC_URLS).permitAll()
                .requestMatchers(HttpMethod.GET, PUBLIC_GET_URLS).permitAll()
                .requestMatchers(HttpMethod.POST, PUBLIC_POST_URLS).permitAll()
                .requestMatchers(HttpMethod.GET, ADMIN_GET_URLS).hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, ADMIN_PATCH_URLS).hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/contents/**").authenticated() // 조회는 로그인한 유저 모두
                .requestMatchers("/api/contents/**").hasRole("ADMIN")                // 생성, 수정, 삭제는 관리자만
                .anyRequest().authenticated()
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(handling -> handling
                .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                .accessDeniedHandler(jwtAccessDeniedHandler)
            );

        return http.build();
    }

    @Bean
    public static CsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }
}
