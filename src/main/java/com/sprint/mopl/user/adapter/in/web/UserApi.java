package com.sprint.mopl.user.adapter.in.web;

import java.util.UUID;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.common.exception.ErrorResponse;
import com.sprint.mopl.common.pagination.CursorResponse;
import com.sprint.mopl.user.adapter.in.web.dto.UserCreateRequest;
import com.sprint.mopl.user.adapter.in.web.dto.UserLockedUpdateRequest;
import com.sprint.mopl.user.adapter.in.web.dto.UserRoleUpdateRequest;
import com.sprint.mopl.user.adapter.in.web.dto.UserSearchRequest;
import com.sprint.mopl.user.adapter.in.web.dto.UserUpdateRequest;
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

    @Operation(summary = "[어드민] 사용자 목록 조회", description = "관리자가 회원 목록을 커서 페이지네이션으로 조회합니다.")
    @ApiResponse(responseCode = "200", description = "목록 조회 성공")
    @ApiResponse(responseCode = "400", description = "필수 조건 누락이나 잘못된 조회 조건",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "로그인하지 않았거나 유효하지 않은 토큰",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "관리자가 아닌 회원의 요청",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    CursorResponse<UserDto> getUsers(@Parameter(hidden = true) TokenSubject principal,
        @ParameterObject @Valid UserSearchRequest request);

    @Operation(summary = "사용자 상세 조회", description = "회원 ID로 프로필을 조회합니다.")
    @ApiResponse(responseCode = "200", description = "프로필 조회 성공")
    @ApiResponse(responseCode = "401", description = "로그인하지 않았거나 유효하지 않은 토큰",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "없는 회원",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    UserDto getProfile(UUID userId);

    @Operation(summary = "프로필 수정", description = "본인의 이름과 프로필 이미지를 수정합니다. 이미지를 보내지 않으면 기존 이미지를 유지합니다.")
    // Swagger 화면이 request 를 JSON 으로 보내게 한다. 없으면 화면에서 실행할 때 실패한다
    @RequestBody(content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
        encoding = @Encoding(name = "request", contentType = MediaType.APPLICATION_JSON_VALUE)))
    @ApiResponse(responseCode = "200", description = "프로필 수정 성공")
    @ApiResponse(responseCode = "401", description = "로그인하지 않았거나 유효하지 않은 토큰",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "본인이 아닌 회원의 프로필 수정",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    UserDto updateProfile(@Parameter(hidden = true) TokenSubject principal, UUID userId,
        @Valid UserUpdateRequest request, MultipartFile image);

    @Operation(summary = "[어드민] 권한 변경", description = "관리자가 회원의 권한을 ADMIN 또는 USER 로 변경합니다.")
    @ApiResponse(responseCode = "204", description = "권한 변경 성공")
    @ApiResponse(responseCode = "400", description = "권한 값이 없거나 ADMIN, USER 가 아닌 값",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "로그인하지 않았거나 유효하지 않은 토큰",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "관리자가 아닌 회원의 요청",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "없는 회원",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    void updateUserRole(@Parameter(hidden = true) TokenSubject principal, UUID userId,
        @Valid UserRoleUpdateRequest request);

    @Operation(summary = "[어드민] 계정 잠금 상태 변경", description = "관리자가 회원 계정을 잠그거나 잠금을 해제합니다.")
    @ApiResponse(responseCode = "204", description = "잠금 상태 변경 성공")
    @ApiResponse(responseCode = "400", description = "잠금 상태가 없거나 true, false 로 읽을 수 없는 값",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "로그인하지 않았거나 유효하지 않은 토큰",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "관리자가 아닌 회원의 요청",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "없는 회원",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    void updateUserLocked(@Parameter(hidden = true) TokenSubject principal, UUID userId,
        @Valid UserLockedUpdateRequest request);
}
