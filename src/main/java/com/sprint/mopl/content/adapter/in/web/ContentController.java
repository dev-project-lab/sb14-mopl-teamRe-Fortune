package com.sprint.mopl.content.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 콘텐츠 API 컨트롤러. ContentFacade 에만 의존한다.
 */
@RestController
@RequestMapping("/api/contents")
public class ContentController implements ContentApi {
}
