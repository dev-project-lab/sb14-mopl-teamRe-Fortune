package com.sprint.mopl.content.domain;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.sprint.mopl.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "content_tags")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ContentTag extends BaseEntity {

    @Column(nullable = false)
    private UUID contentId;

    @Column(nullable = false, length = 50)
    private String tagName;

    public static ContentTag create(UUID contentId, String tagName) {
        ContentTag tag = new ContentTag();
        tag.contentId = contentId;
        tag.tagName = tagName;
        return tag;
    }
}
