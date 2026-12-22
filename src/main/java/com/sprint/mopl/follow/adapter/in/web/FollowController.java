package com.sprint.mopl.follow.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 팔로우 API 컨트롤러. FollowFacade 에만 의존한다.
 */
@RestController
@RequestMapping("/api/follows")
public class FollowController implements FollowApi {
}
