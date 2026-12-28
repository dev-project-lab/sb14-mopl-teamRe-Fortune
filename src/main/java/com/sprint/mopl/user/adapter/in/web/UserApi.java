package com.sprint.mopl.user.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import com.sprint.mopl.common.exception.ErrorResponse;
import com.sprint.mopl.user.adapter.in.web.dto.UserCreateRequest;
import com.sprint.mopl.user.application.dto.UserDto;

/**
 * 사용자 API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, UserController 가 구현한다.
 */
@Tag(name = "사용자 관리", description = "사용자 API")
public interface UserApi {

    @Operation(summary = "회원가입", description = "이름, 이메일, 비밀번호로 일반 회원 계정을 만듭니다.")
    @SecurityRequirements // 로그인 없이 호출
    @ApiResponse(responseCode = "201", description = "회원가입 성공")
    @ApiResponse(responseCode = "409", description = "이미 사용 중인 이메일",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    UserDto signup(@Valid UserCreateRequest request);
}
