package com.sprint.mopl.auth.application.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

/**
 * 인증 서비스.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;

    public void authenticate(String email, String password) {
        authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, password));
    }
}

