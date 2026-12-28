package com.sprint.mopl.conversation.application.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.sprint.mopl.common.config.GlobalMapperConfig;
import com.sprint.mopl.conversation.application.dto.DirectMessageRow;
import com.sprint.mopl.conversation.domain.DirectMessage;

@Mapper(config = GlobalMapperConfig.class)
public interface DirectMessageMapper {

    @Mapping(target = "conversationId", source = "conversation.id")
    DirectMessageRow toRow(DirectMessage message);
}
