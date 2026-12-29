package com.sprint.mopl.content.adapter.in.web;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import com.sprint.mopl.common.exception.ErrorResponse;
import com.sprint.mopl.content.adapter.in.web.dto.ContentCreateRequest;
import com.sprint.mopl.content.adapter.in.web.dto.ContentUpdateRequest;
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

    @Operation(summary = "콘텐츠 생성", description = "콘텐츠 정보와 썸네일 이미지로 콘텐츠를 만듭니다.")
    // Swagger 화면이 request 를 JSON 으로 보내게 한다. 없으면 화면에서 실행할 때 실패한다
    @RequestBody(content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
        encoding = @Encoding(name = "request", contentType = MediaType.APPLICATION_JSON_VALUE)))
    @ApiResponse(responseCode = "201", description = "콘텐츠 생성 성공")
    ContentDto create(@Valid ContentCreateRequest request, MultipartFile thumbnail);

    @Operation(summary = "콘텐츠 수정", description = "콘텐츠 정보를 수정합니다. 썸네일을 보내지 않으면 기존 이미지를 유지합니다.")
    // Swagger 화면이 request 를 JSON 으로 보내게 한다. 없으면 화면에서 실행할 때 실패한다
    @RequestBody(content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
        encoding = @Encoding(name = "request", contentType = MediaType.APPLICATION_JSON_VALUE)))
    @ApiResponse(responseCode = "200", description = "콘텐츠 수정 성공")
    @ApiResponse(responseCode = "404", description = "없는 콘텐츠",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    ContentDto update(UUID contentId, @Valid ContentUpdateRequest request, MultipartFile thumbnail);
}
