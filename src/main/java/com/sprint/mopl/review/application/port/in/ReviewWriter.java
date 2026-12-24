package com.sprint.mopl.review.application.port.in;

import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.review.application.dto.ReviewDto;
import com.sprint.mopl.review.application.dto.ReviewUpdateCommand;

/**
 * Review 변경용 인바운드 포트.
 * 기본 생성, 수정, 삭제만 선언한다.
 */
public interface ReviewWriter {

    ReviewDto update(ReviewUpdateCommand command, UserSummary author);
}
