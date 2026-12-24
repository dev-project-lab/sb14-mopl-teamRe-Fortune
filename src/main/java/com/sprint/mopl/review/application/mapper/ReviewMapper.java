package com.sprint.mopl.review.application.mapper;

import org.mapstruct.Mapper;

import com.sprint.mopl.common.config.GlobalMapperConfig;
import com.sprint.mopl.common.dto.UserSummary;
import com.sprint.mopl.review.application.dto.ReviewDto;
import com.sprint.mopl.review.domain.Review;

@Mapper(config = GlobalMapperConfig.class)
public interface ReviewMapper {

    ReviewDto toDto(Review review, UserSummary author);
}
