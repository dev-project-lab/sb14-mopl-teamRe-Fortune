package com.sprint.mopl.follow.adapter.in.web;

import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 팔로우 API의 Swagger 문서용 인터페이스.
 * 엔드포인트별 @Operation, @ApiResponse 등 문서 어노테이션은 여기에 선언하고, FollowController 가 구현한다.
 */
@Tag(name = "팔로우 관리", description = "팔로우 API")
public interface FollowApi {
}
