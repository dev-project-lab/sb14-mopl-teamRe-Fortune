package com.sprint.mopl.playlist.adapter.in.web;

import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 플레이리스트 API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, PlaylistController 가 구현한다.
 */
@Tag(name = "플레이리스트 관리", description = "플레이리스트 API")
public interface PlaylistApi {
}
