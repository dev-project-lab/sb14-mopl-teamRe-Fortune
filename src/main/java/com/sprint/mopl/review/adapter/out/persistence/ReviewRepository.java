package com.sprint.mopl.review.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.review.domain.Review;

public interface ReviewRepository extends JpaRepository<Review, UUID>, ReviewQueryRepository {
}
