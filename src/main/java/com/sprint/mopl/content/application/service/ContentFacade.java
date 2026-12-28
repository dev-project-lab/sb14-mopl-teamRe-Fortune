package com.sprint.mopl.content.application.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.content.application.dto.ContentDto;

/**
 * Content 유스케이스의 진입점.
 * ContentService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class ContentFacade {

    private final ContentService contentService;

    public ContentDto find(UUID contentId) {
        return contentService.find(contentId);
    }
}
