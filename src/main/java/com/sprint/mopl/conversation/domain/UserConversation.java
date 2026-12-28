package com.sprint.mopl.conversation.domain;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.sprint.mopl.common.entity.BaseEntity;

@Entity
@Getter
@Table(name = "user_conversations")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserConversation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @Column(nullable = false)
    private UUID userId;

    private boolean hasUnread;

    public static UserConversation create(Conversation conversation, UUID userId) {
        UserConversation participant = new UserConversation();
        participant.conversation = conversation;
        participant.userId = userId;
        return participant;
    }

    public boolean belongsTo(UUID userId) {
        return this.userId.equals(userId);
    }
}
