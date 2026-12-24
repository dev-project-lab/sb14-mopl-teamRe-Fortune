package com.sprint.mopl.review.application.service;

import java.util.Map;
import java.util.UUID;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.review.adapter.out.persistence.ReviewRepository;
import com.sprint.mopl.review.application.dto.ReviewDto;
import com.sprint.mopl.review.application.dto.ReviewUpdateCommand;
import com.sprint.mopl.review.application.mapper.ReviewMapper;
import com.sprint.mopl.review.application.port.in.ReviewReader;
import com.sprint.mopl.review.application.port.in.ReviewWriter;
import com.sprint.mopl.review.domain.Review;
import com.sprint.mopl.review.domain.ReviewErrorCode;

/**
 * Review 도메인 서비스.
 * 입력을 완전한 Review Entity 로 변환하고, Entity 를 기준으로 처리한다.
 *
 * <p>기본 CRUD 는 ReviewReader, ReviewWriter 를 구현한다.
 * 특정 컬럼만 수정하는 것처럼 기본 CRUD 가 아닌 기능은 Reader, Writer 에 추가하지 않고,
 * application/port/in 에 별도 인터페이스를 만들어 이 서비스에서 구현한다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService implements ReviewReader, ReviewWriter {

    private final ReviewRepository reviewRepository;
    private final ReviewMapper reviewMapper;

    @Override
    @Transactional
    public ReviewDto update(ReviewUpdateCommand command, UserSummary author) {
        Review review = getReview(command.reviewId());
        if (!review.isWrittenBy(author.userId())) {
            throw new MoplException(ReviewErrorCode.REVIEW_NOT_OWNED,
                Map.of("reviewId", command.reviewId()));
        }
        review.update(command.text(), command.rating());
        try {
            reviewRepository.flush(); // 커밋 전에 충돌을 확인해 409로 알려 준다
        } catch (OptimisticLockingFailureException exception) {
            throw new MoplException(ReviewErrorCode.REVIEW_UPDATE_CONFLICT,
                Map.of("reviewId", command.reviewId()), exception);
        }
        return reviewMapper.toDto(review, author);
    }

    private Review getReview(UUID reviewId) {
        return reviewRepository.findById(reviewId)
            .orElseThrow(() -> new MoplException(ReviewErrorCode.REVIEW_NOT_FOUND,
                Map.of("reviewId", reviewId)));
    }
}
