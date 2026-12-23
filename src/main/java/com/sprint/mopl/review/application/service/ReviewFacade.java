package com.sprint.mopl.review.application.service;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Review 유스케이스의 진입점.
 * ReviewService 를 호출해 흐름을 조합한다.
 */
@Component
@RequiredArgsConstructor
public class ReviewFacade {

    private final ReviewService reviewService;
}
