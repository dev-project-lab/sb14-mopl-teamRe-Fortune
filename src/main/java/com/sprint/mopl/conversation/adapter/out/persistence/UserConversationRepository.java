package com.sprint.mopl.conversation.adapter.out.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mopl.conversation.domain.UserConversation;

/**
 * 대화방의 참여자 두 명을 방, 마지막 메시지와 함께 쿼리 한 번으로 읽는다. 방이 없으면 빈 목록이다.
 */
public interface UserConversationRepository extends JpaRepository<UserConversation, UUID> {

    @EntityGraph(attributePaths = "conversation.lastMessage")
    List<UserConversation> findAllByConversationId(UUID conversationId);

    @EntityGraph(attributePaths = "conversation.lastMessage")
    List<UserConversation> findAllByConversationPairKey(String pairKey);
}
