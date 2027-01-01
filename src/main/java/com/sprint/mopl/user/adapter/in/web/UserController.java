package com.sprint.mopl.user.adapter.in.web;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.common.pagination.CursorResponse;
import com.sprint.mopl.user.adapter.in.web.dto.UserCreateRequest;
import com.sprint.mopl.user.adapter.in.web.dto.UserLockedUpdateRequest;
import com.sprint.mopl.user.adapter.in.web.dto.UserRoleUpdateRequest;
import com.sprint.mopl.user.adapter.in.web.dto.UserSearchRequest;
import com.sprint.mopl.user.adapter.in.web.dto.UserUpdateRequest;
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

    @Override
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public CursorResponse<UserDto> getUsers(
        @AuthenticationPrincipal TokenSubject principal,
        @ModelAttribute @Valid UserSearchRequest request
    ) {
        return userFacade.getUsers(request.toCommand(principal.userId()));
    }

    @GetMapping("/{userId}")
    @ResponseStatus(HttpStatus.OK)
    public UserDto getProfile(
        @PathVariable UUID userId
    ) {
        return userFacade.getUser(userId);
    }

    @ResponseStatus(HttpStatus.OK)
    @PatchMapping(value = "/{userId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserDto updateProfile(
        @AuthenticationPrincipal TokenSubject principal,
        @PathVariable UUID userId,
        @RequestPart UserUpdateRequest request,
        @RequestPart(required = false, name = "image") MultipartFile profile
    ) {
        return userFacade.updateProfile(request.toCommand(principal.userId(), userId), profile);
    }

    @PatchMapping("/{userId}/role")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateUserRole(
        @AuthenticationPrincipal TokenSubject principal,
        @PathVariable UUID userId,
        @RequestBody @Valid UserRoleUpdateRequest request
    ) {
        userFacade.updateUserRole(request.toCommand(principal.userId(), userId));
    }

    @PatchMapping("/{userId}/locked")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateUserLocked(
        @AuthenticationPrincipal TokenSubject principal,
        @PathVariable UUID userId,
        @RequestBody @Valid UserLockedUpdateRequest request
    ) {
        userFacade.updateUserLocked(request.toCommand(principal.userId(), userId));
    }
}
