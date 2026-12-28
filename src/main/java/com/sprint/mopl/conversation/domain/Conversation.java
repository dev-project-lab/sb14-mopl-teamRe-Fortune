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
@Table(name = "conversations")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Conversation extends BaseEntity {

    public static final String PAIR_KEY_UNIQUE_CONSTRAINT = "uq_conversations_pair_key";

    @Column(nullable = false, length = 80)
    private String pairKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "last_message_id")
    private DirectMessage lastMessage; // 첫 메시지 전에는 null

    public static Conversation create(UUID userId, UUID withUserId) {
        Conversation conversation = new Conversation();
        conversation.pairKey = pairKeyOf(userId, withUserId);
        return conversation;
    }

    /**
     * 두 회원 ID를 "작은 값:큰 값"으로 잇는다. 누가 먼저 만들어도 같은 값이 나온다.
     */
    public static String pairKeyOf(UUID userId, UUID withUserId) {
        String first = userId.toString();
        String second = withUserId.toString();
        return first.compareTo(second) <= 0 ? first + ":" + second : second + ":" + first;
    }
}
