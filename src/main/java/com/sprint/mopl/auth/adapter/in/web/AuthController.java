package com.sprint.mopl.auth.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.auth.adapter.in.web.dto.LoginRequest;
import com.sprint.mopl.auth.application.dto.JwtDto;
import com.sprint.mopl.auth.application.service.AuthFacade;

/**
 * 인증 API 컨트롤러. AuthFacade 에만 의존한다.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController implements AuthApi {

    private final AuthFacade authFacade;

    @Override
    @PostMapping(value = "sign-in", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    @ResponseStatus(HttpStatus.OK)
    public JwtDto signIn(
        @ModelAttribute @Valid LoginRequest request
    ) {
        return authFacade.signIn(request.toCommand());
    }
}
