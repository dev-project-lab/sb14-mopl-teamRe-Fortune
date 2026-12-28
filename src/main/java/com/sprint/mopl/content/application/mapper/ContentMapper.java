package com.sprint.mopl.content.application.mapper;

import java.util.List;

import org.mapstruct.Mapper;

import com.sprint.mopl.common.config.GlobalMapperConfig;
import com.sprint.mopl.common.dto.ContentSummary;
import com.sprint.mopl.content.application.dto.ContentDto;
import com.sprint.mopl.content.domain.Content;

@Mapper(config = GlobalMapperConfig.class)
public interface ContentMapper {

    ContentSummary toSummary(Content content, String thumbnailUrl, List<String> tags);

    ContentDto toDto(Content content, String thumbnailUrl, List<String> tags);
}
