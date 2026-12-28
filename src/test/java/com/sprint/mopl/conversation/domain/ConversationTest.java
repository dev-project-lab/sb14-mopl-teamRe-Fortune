package com.sprint.mopl.conversation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConversationTest {

    @Test
    @DisplayName("누가 먼저 만들어도 참여자 키는 작은 값:큰 값으로 같다")
    void pairKeyIgnoresOrder() {
        // UUID.compareTo 는 f로 시작하는 값을 더 작다고 보므로 글자 순서와 다르다
        UUID small = UUID.fromString("00000000-0000-7000-8000-000000000001");
        UUID large = UUID.fromString("f0000000-0000-7000-8000-000000000001");

        assertThat(Conversation.pairKeyOf(small, large)).isEqualTo(small + ":" + large);
        assertThat(Conversation.pairKeyOf(large, small)).isEqualTo(small + ":" + large);
    }
}
