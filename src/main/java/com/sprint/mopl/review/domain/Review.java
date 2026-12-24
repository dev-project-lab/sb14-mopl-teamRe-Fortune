package com.sprint.mopl.review.domain;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.sprint.mopl.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "reviews")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review extends BaseEntity {

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private UUID contentId;

    @Column(nullable = false)
    private String text;

    @Column(nullable = false, precision = 2, scale = 1)
    private BigDecimal rating;

    @Version // 동시에 수정하면 먼저 저장한 쪽만 성공한다
    @Column(nullable = false)
    private long version;

    public static Review create(UUID userId, UUID contentId, String text, BigDecimal rating) {
        Review review = new Review();
        review.userId = userId;
        review.contentId = contentId;
        review.text = text;
        review.rating = rating;
        return review;
    }

    public void update(String text, BigDecimal rating) {
        if (text != null) { // 보내지 않은 값은 그대로 둔다
            this.text = text;
        }
        if (rating != null) {
            this.rating = rating;
        }
    }

    public boolean isWrittenBy(UUID userId) {
        return this.userId.equals(userId);
    }
}
