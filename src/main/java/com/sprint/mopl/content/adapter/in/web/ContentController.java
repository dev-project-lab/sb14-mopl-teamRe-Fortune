package com.sprint.mopl.content.adapter.in.web;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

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
}
