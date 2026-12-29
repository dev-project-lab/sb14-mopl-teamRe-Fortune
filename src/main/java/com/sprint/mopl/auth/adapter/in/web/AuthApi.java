package com.sprint.mopl.auth.adapter.in.web;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import com.sprint.mopl.auth.adapter.in.web.dto.LoginRequest;
import com.sprint.mopl.auth.application.dto.JwtDto;
import com.sprint.mopl.common.exception.ErrorResponse;

/**
 * 인증 API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, AuthController 가 구현한다.
 */
@Tag(name = "인증 관리", description = "인증 API")
public interface AuthApi {

    @Operation(summary = "로그인", description = "SecurityFilterChain에서 처리합니다.",
        requestBody = @RequestBody(required = true, content = @Content(
            mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            schema = @Schema(implementation = LoginRequest.class))))
    @SecurityRequirements // 로그인 없이 호출
    @ApiResponse(responseCode = "200", description = "로그인 성공")
    @ApiResponse(responseCode = "400", description = "이메일 또는 비밀번호 누락",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "이메일 또는 비밀번호 불일치, 잠긴 계정",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(value = "/sign-in", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    default JwtDto signIn(@Parameter(hidden = true) @Valid LoginRequest request) {
        throw new IllegalStateException("로그인 필터가 처리해야 하는 요청입니다.");
    }
}
