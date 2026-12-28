package com.sprint.mopl.content.adapter.in.web;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.sprint.mopl.common.exception.ErrorResponse;
import com.sprint.mopl.content.application.dto.ContentDto;

/**
 * 콘텐츠 API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, ContentController 가 구현한다.
 */
@Tag(name = "콘텐츠 관리", description = "콘텐츠 API")
public interface ContentApi {

    @Operation(summary = "콘텐츠 단건 조회", description = "콘텐츠 ID로 상세 정보를 조회합니다.")
    @ApiResponse(responseCode = "200", description = "콘텐츠 조회 성공")
    @ApiResponse(responseCode = "404", description = "없는 콘텐츠",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    ContentDto find(UUID contentId);
}
