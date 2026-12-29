package com.sprint.mopl.content.domain;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.sprint.mopl.common.dto.ContentType;
import com.sprint.mopl.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "contents")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Content extends BaseEntity {

    @Convert(converter = ContentTypeConverter.class)
    @Column(nullable = false, length = 20)
    private ContentType type;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(length = 500)
    private String thumbnailKey;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal ratingSum = BigDecimal.ZERO;

    private int reviewCount;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal averageRating = BigDecimal.ZERO;

    private long watcherCount;

    public static Content create(ContentType type, String title, String description, String thumbnailKey) {
        Content content = new Content();
        content.type = type;
        content.title = title;
        content.description = description;
        content.thumbnailKey = thumbnailKey;
        return content;
    }

    public void update(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public void updateThumbnailKey(String thumbnailKey) {
        this.thumbnailKey = thumbnailKey;
    }
}
