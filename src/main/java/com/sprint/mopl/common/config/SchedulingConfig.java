package com.sprint.mopl.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * {@code @Scheduled}를 켠다. 기본 설정에서는 스레드 하나가 모든 예약 작업을 차례로 실행하므로, 오래 걸리는 작업은 넣지 않는다.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
