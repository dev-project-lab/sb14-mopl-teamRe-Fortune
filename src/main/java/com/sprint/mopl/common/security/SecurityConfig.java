package com.sprint.mopl.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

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

    // GET 요청 허용 (CSRF 토큰 발급)
    private static final String[] PUBLIC_GET_URLS = {
        "/api/auth/csrf-token"
    };

    // POST 요청 허용 (회원가입, 로그인, 토큰 재발급, 비밀번호 재설정)
    private static final String[] PUBLIC_POST_URLS = {
        "/api/users",
        "/api/auth/sign-in",
        "/api/auth/refresh",
        "/api/auth/reset-password"
    };

    private final AuthenticationSuccessHandler loginSuccessHandler;
    private final AuthenticationFailureHandler loginFailureHandler;
    private final OncePerRequestFilter jwtAuthenticationFilter;
    private final AuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final LogoutHandler logoutHandler;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        http
            .csrf(AbstractHttpConfigurer::disable)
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
                .requestMatchers(PUBLIC_URLS).permitAll()
                .requestMatchers(HttpMethod.GET, PUBLIC_GET_URLS).permitAll()
                .requestMatchers(HttpMethod.POST, PUBLIC_POST_URLS).permitAll()
                .requestMatchers("/api/auth/test").authenticated() // TODO: 임시
                // TODO: 타 도메인 개발을 위해 임시로 모든 요청 허용. 개발 완료 후 authenticated()로 변경 예정.
                .anyRequest().permitAll()
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(handling -> handling
                .authenticationEntryPoint(jwtAuthenticationEntryPoint));

        return http.build();
    }

    // 비밀번호 암호화
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
