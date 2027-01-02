package com.sprint.mopl.sse.adapter.in.web;

import java.util.UUID;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.common.exception.ErrorResponse;

/**
 * SSE API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, SseController 가 구현한다.
 */
@Tag(name = "SSE", description = "SSE 구독 API")
public interface SseApi {

    @Operation(summary = "SSE 연결", description = "연결을 열어 두고 알림과 새 메시지를 받습니다. 이벤트가 없어도 30초마다 신호를 보냅니다.")
    @ApiResponse(responseCode = "200", description = "연결 성공")
    @ApiResponse(responseCode = "401", description = "로그인하지 않음",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    SseEmitter connect(
        @Parameter(hidden = true) TokenSubject subject,
        @Parameter(description = "마지막으로 받은 이벤트의 ID. 아직 쓰지 않습니다.") UUID lastEventId
    );
}
