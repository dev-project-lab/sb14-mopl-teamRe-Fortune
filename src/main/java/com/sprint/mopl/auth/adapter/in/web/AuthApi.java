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
import jakarta.servlet.http.HttpServletResponse;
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
    @ApiResponse(responseCode = "401", description = "이메일 또는 비밀번호 불일치, 잠긴 계정",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(value = "/sign-in", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    default JwtDto signIn(@Parameter(hidden = true) @Valid LoginRequest request) {
        throw new IllegalStateException("로그인 필터가 처리해야 하는 요청입니다.");
    }

    @Operation(summary = "토큰 재발급",
        description = "REFRESH_TOKEN 쿠키로 액세스 토큰을 재발급합니다. 쿠키는 로그인할 때 발급됩니다.")
    @SecurityRequirements
    @ApiResponse(responseCode = "200", description = "토큰 재발급 성공")
    @ApiResponse(responseCode = "400", description = "리프레시 토큰 쿠키 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "만료되었거나 일치하지 않는 리프레시 토큰",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    JwtDto reissueToken(
        @Parameter(hidden = true) String refreshToken,
        @Parameter(hidden = true) HttpServletResponse response
    );

    @Operation(summary = "로그아웃", description = "SecurityFilterChain에서 처리합니다. [REFRESH_TOKEN 쿠키를 만료시킵니다.]")
    @SecurityRequirements
    @ApiResponse(responseCode = "204", description = "로그아웃 성공")
    @PostMapping("/sign-out")
    default void signOut() {
        throw new IllegalStateException("로그아웃 필터가 처리해야 하는 요청입니다.");
    }

    @Operation(summary = "CSRF 토큰 발급",
        description = "XSRF-TOKEN 쿠키를 내려줍니다. GET이 아닌 요청은 이 쿠키 값을 X-XSRF-TOKEN 헤더에 넣어야 합니다.")
    @SecurityRequirements // 로그인 없이 호출
    @ApiResponse(responseCode = "204", description = "토큰 발급 성공 (본문 없음, XSRF-TOKEN 쿠키)")
    void getCsrfToken();
}
