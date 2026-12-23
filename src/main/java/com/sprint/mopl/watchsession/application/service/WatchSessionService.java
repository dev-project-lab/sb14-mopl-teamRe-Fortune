package com.sprint.mopl.watchsession.application.service;

import org.springframework.stereotype.Service;

import com.sprint.mopl.watchsession.application.port.in.WatchSessionReader;
import com.sprint.mopl.watchsession.application.port.in.WatchSessionWriter;

/**
 * WatchSession 도메인 서비스.
 * 입력을 완전한 WatchSession Entity 로 변환하고, Entity 를 기준으로 처리한다.
 */
@Service
public class WatchSessionService implements WatchSessionReader, WatchSessionWriter {
}
