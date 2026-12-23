package com.sprint.mopl.watchsession.adapter.in.web;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.watchsession.application.service.WatchSessionFacade;

/**
 * 시청 세션 API 컨트롤러. WatchSessionFacade 에만 의존한다.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class WatchSessionController implements WatchSessionApi {

    private final WatchSessionFacade watchSessionFacade;
}
