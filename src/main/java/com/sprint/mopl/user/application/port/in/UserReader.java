package com.sprint.mopl.user.application.port.in;

import java.util.UUID;

import com.sprint.mopl.user.application.dto.UserDto;

/**
 * User 상세 조회용 인바운드 포트.
 * 상태를 바꾸지 않는 기본 조회(단건 조회, 검색)만 선언한다.
 */
public interface UserReader {
    UserDto getUserById(UUID userId);

    UserDto getUserByEmail(String email);
}
