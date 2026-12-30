package com.sprint.mopl.user.adapter.in.web;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.user.adapter.in.web.dto.UserCreateRequest;
import com.sprint.mopl.user.application.dto.UserDto;
import com.sprint.mopl.user.application.service.UserFacade;

/**
 * 사용자 API 컨트롤러. UserFacade 에만 의존한다.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController implements UserApi {

    private final UserFacade userFacade;

    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto signup(
        @RequestBody UserCreateRequest request
    ) {
        log.info("사용자 생성 요청");
        UserDto user = userFacade.signup(request.toCommand());
        log.info("사용자 생성 완료 - userId: {}", user.id());
        return user;
    }

    @GetMapping("/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public UserDto getProfile(
        @PathVariable UUID userId
    ) {
        return userFacade.getUser(userId);
    }
}
