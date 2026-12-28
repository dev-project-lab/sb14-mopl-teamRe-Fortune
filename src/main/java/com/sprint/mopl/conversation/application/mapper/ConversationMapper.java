package com.sprint.mopl.conversation.application.mapper;

import java.util.UUID;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.sprint.mopl.common.config.GlobalMapperConfig;
import com.sprint.mopl.conversation.application.dto.ConversationRow;
import com.sprint.mopl.conversation.domain.UserConversation;

@Mapper(config = GlobalMapperConfig.class, uses = DirectMessageMapper.class)
public interface ConversationMapper {

    @Mapping(target = "id", source = "mine.conversation.id")
    @Mapping(target = "lastestMessage", source = "mine.conversation.lastMessage")
    ConversationRow toRow(UserConversation mine, UUID withUserId);
}
