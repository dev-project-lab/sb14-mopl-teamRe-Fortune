package com.sprint.mopl.auth.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.auth.application.service.AuthFacade;

/**
 * 인증 API 컨트롤러. AuthFacade 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController implements AuthApi {

    private final AuthFacade authFacade;
}
