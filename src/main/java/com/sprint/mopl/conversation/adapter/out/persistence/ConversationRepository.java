package com.sprint.mopl.conversation.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.conversation.domain.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, UUID>, ConversationQueryRepository {
}
