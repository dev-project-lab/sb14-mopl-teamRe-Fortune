package com.sprint.mopl.review.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;

import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.review.adapter.out.persistence.ReviewRepository;
import com.sprint.mopl.review.application.dto.ReviewDto;
import com.sprint.mopl.review.application.dto.ReviewUpdateCommand;
import com.sprint.mopl.review.application.mapper.ReviewMapper;
import com.sprint.mopl.review.domain.Review;
import com.sprint.mopl.review.domain.ReviewErrorCode;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    private static final UUID REVIEW_ID = UUID.randomUUID();
    private static final UserSummary AUTHOR = new UserSummary(UUID.randomUUID(), "작성자", null);

    @Mock
    private ReviewRepository reviewRepository;

    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ReviewService(reviewRepository, Mappers.getMapper(ReviewMapper.class));
        Review review = Review.create(AUTHOR.userId(), UUID.randomUUID(), "처음 내용", new BigDecimal("3.0"));
        given(reviewRepository.findById(REVIEW_ID)).willReturn(Optional.of(review));
    }

    @Test
    @DisplayName("보내지 않은 값은 그대로 두고 리뷰를 수정한다")
    void updateKeepsMissingValues() {
        ReviewDto updated = reviewService.update(
            new ReviewUpdateCommand(REVIEW_ID, "바꾼 내용", null), AUTHOR);

        assertThat(updated.text()).isEqualTo("바꾼 내용");
        assertThat(updated.rating()).isEqualTo(3.0);
    }

    @Test
    @DisplayName("다른 회원의 리뷰는 수정할 수 없다")
    void updateByOtherUserFails() {
        UserSummary other = new UserSummary(UUID.randomUUID(), "다른 회원", null);

        assertThatThrownBy(() -> reviewService.update(
            new ReviewUpdateCommand(REVIEW_ID, "바꾼 내용", null), other))
            .isInstanceOf(MoplException.class)
            .hasMessage(ReviewErrorCode.REVIEW_NOT_OWNED.getMessage());
    }

    @Test
    @DisplayName("다른 요청이 먼저 수정한 리뷰는 덮어쓰지 않고 충돌로 알린다")
    void concurrentUpdateFails() {
        willThrow(new OptimisticLockingFailureException("version 불일치"))
            .given(reviewRepository).flush();

        assertThatThrownBy(() -> reviewService.update(
            new ReviewUpdateCommand(REVIEW_ID, "바꾼 내용", null), AUTHOR))
            .isInstanceOf(MoplException.class)
            .hasMessage(ReviewErrorCode.REVIEW_UPDATE_CONFLICT.getMessage());
    }
}
