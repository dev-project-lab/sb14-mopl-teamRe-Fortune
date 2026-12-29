package com.sprint.mopl.content.adapter.in.web;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.content.adapter.in.web.dto.ContentCreateRequest;
import com.sprint.mopl.content.adapter.in.web.dto.ContentUpdateRequest;
import com.sprint.mopl.content.application.dto.ContentDto;
import com.sprint.mopl.content.application.service.ContentFacade;

/**
 * 콘텐츠 API 컨트롤러. ContentFacade 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/contents")
public class ContentController implements ContentApi {

    private final ContentFacade contentFacade;

    @Override
    @GetMapping("/{contentId}")
    public ContentDto find(@PathVariable UUID contentId) {
        return contentFacade.find(contentId);
    }

    @Override
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ContentDto create(
        @RequestPart ContentCreateRequest request,
        @RequestPart(required = false) MultipartFile thumbnail
    ) {
        return contentFacade.create(request.toCommand(), thumbnail);
    }

    @Override
    @PatchMapping(value = "/{contentId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ContentDto update(
        @PathVariable UUID contentId,
        @RequestPart ContentUpdateRequest request,
        @RequestPart(required = false) MultipartFile thumbnail
    ) {
        return contentFacade.update(contentId, request.toCommand(), thumbnail);
    }
}
