package com.sprint.mopl.sse.adapter.in.web;

import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * SSE API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, SseController 가 구현한다.
 */
@Tag(name = "SSE", description = "SSE 구독 API")
public interface SseApi {
}
