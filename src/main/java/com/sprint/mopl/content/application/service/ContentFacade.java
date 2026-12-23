package com.sprint.mopl.content.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Content 유스케이스의 진입점.
 * ContentService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class ContentFacade {

    private final ContentService contentService;
}
