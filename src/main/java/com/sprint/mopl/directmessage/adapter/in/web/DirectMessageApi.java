package com.sprint.mopl.directmessage.adapter.in.web;

import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 다이렉트 메시지 API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, DirectMessageController 가 구현한다.
 */
@Tag(name = "DirectMessage", description = "다이렉트 메시지 API")
public interface DirectMessageApi {
}
