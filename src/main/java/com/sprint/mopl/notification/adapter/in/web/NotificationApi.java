package com.sprint.mopl.notification.adapter.in.web;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.sprint.mopl.common.dto.TokenSubject;
import com.sprint.mopl.common.exception.ErrorResponse;

/**
 * 알림 API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, NotificationController 가 구현한다.
 */
@Tag(name = "알림", description = "알림 API")
public interface NotificationApi {

    @Operation(summary = "알림 읽음 처리", description = "내가 받은 알림을 읽음 처리합니다. 읽은 알림은 삭제됩니다.")
    @ApiResponse(responseCode = "204", description = "알림 읽음 처리 성공")
    @ApiResponse(responseCode = "403", description = "다른 회원의 알림",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "없는 알림",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    void delete(@Parameter(hidden = true) TokenSubject subject, UUID notificationId);
}
