package com.sprint.mopl.conversation.domain;

import jakarta.persistence.Entity;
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

    public static UserConversation create() {
        return new UserConversation();
    }
}
