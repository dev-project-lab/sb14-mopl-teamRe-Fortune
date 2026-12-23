package com.sprint.mopl.user.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.user.application.service.UserFacade;

/**
 * 사용자 API 컨트롤러. UserFacade 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController implements UserApi {

    private final UserFacade userFacade;
}
