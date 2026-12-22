package com.sprint.mopl.review.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 리뷰 API 컨트롤러. ReviewFacade 에만 의존한다.
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController implements ReviewApi {
}
