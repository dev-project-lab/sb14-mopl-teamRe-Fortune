package com.sprint.mopl.user.application.port.in;

import java.util.UUID;

import com.sprint.mopl.user.domain.User;

/**
 * User 변경용 인바운드 포트.
 * 기본 생성, 삭제만 선언한다.
 * 수정은 조회한 Entity 의 메서드로 처리한다. (변경 감지)
 */
public interface UserWriter {
    User create(User user);

    void delete(UUID userId);
}
