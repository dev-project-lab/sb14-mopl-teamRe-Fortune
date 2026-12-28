package com.sprint.mopl.content.application.port.in;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.sprint.mopl.common.dto.ContentSummary;

/**
 * Content 조회용 인바운드 포트.
 * 상태를 바꾸지 않는 기본 조회(단건 조회, 검색)만 선언한다.
 */
public interface ContentReader {

    ContentSummary getSummary(UUID contentId);

    Map<UUID, ContentSummary> getSummaries(Set<UUID> contentIds);
}
