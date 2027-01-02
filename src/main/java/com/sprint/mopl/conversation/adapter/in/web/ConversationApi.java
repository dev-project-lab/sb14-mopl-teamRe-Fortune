package com.sprint.mopl.conversation.adapter.in.web;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.common.exception.ErrorResponse;
import com.sprint.mopl.conversation.adapter.in.web.dto.ConversationCreateRequest;
import com.sprint.mopl.conversation.application.dto.ConversationDto;

/**
 * 대화방 API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, ConversationController 가 구현한다.
 */
@Tag(name = "다이렉트 메시지", description = "대화방 API")
public interface ConversationApi {

    @Operation(summary = "대화방 생성", description = "상대와의 대화방을 만듭니다. 이미 있으면 기존 대화방을 응답합니다.")
    @ApiResponse(responseCode = "200", description = "대화방 생성 성공, 또는 기존 대화방")
    @ApiResponse(responseCode = "404", description = "없는 회원",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    ConversationDto create(@Parameter(hidden = true) TokenSubject subject, @Valid ConversationCreateRequest request);

    @Operation(summary = "특정 사용자와의 대화방 조회", description = "상대 회원의 ID로 나와의 대화방을 찾습니다.")
    @ApiResponse(responseCode = "200", description = "대화방 조회 성공")
    @ApiResponse(responseCode = "404", description = "없는 회원, 또는 그 회원과의 대화방이 없음",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    ConversationDto findWith(
        @Parameter(hidden = true) TokenSubject subject,
        @Parameter(description = "상대 회원의 ID") UUID withUserId
    );

    @Operation(summary = "대화방 정보 조회", description = "내가 참여한 대화방의 정보를 조회합니다.")
    @ApiResponse(responseCode = "200", description = "대화방 조회 성공")
    @ApiResponse(responseCode = "403", description = "참여하지 않은 대화방",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "없는 대화방",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    ConversationDto find(@Parameter(hidden = true) TokenSubject subject, UUID conversationId);
}
