package com.sprint.mopl.conversation.application.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.conversation.adapter.out.persistence.ConversationRepository;
import com.sprint.mopl.conversation.adapter.out.persistence.UserConversationRepository;
import com.sprint.mopl.conversation.application.dto.ConversationCreateCommand;
import com.sprint.mopl.conversation.application.dto.ConversationRow;
import com.sprint.mopl.conversation.application.mapper.ConversationMapper;
import com.sprint.mopl.conversation.application.port.in.ConversationReader;
import com.sprint.mopl.conversation.application.port.in.ConversationWriter;
import com.sprint.mopl.conversation.domain.Conversation;
import com.sprint.mopl.conversation.domain.ConversationErrorCode;
import com.sprint.mopl.conversation.domain.UserConversation;

/**
 * Conversation 도메인 서비스.
 * 입력을 완전한 Conversation Entity 로 변환하고, Entity 를 기준으로 처리한다.
 *
 * <p>기본 CRUD 는 ConversationReader, ConversationWriter 를 구현한다.
 * 특정 컬럼만 수정하는 것처럼 기본 CRUD 가 아닌 기능은 Reader, Writer 에 추가하지 않고,
 * application/port/in 에 별도 인터페이스를 만들어 이 서비스에서 구현한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConversationService implements ConversationReader, ConversationWriter {

    private final ConversationRepository conversationRepository;
    private final UserConversationRepository userConversationRepository;
    private final ConversationMapper conversationMapper;

    /**
     * 이미 있는 상대면 새로 만들지 않고 기존 대화방을 돌려준다.
     * 동시에 만들어 중복이면 CONVERSATION_ALREADY_EXISTS 를 던지고, ConversationFacade 가 기존 대화방을 찾는다.
     */
    @Transactional
    public ConversationRow create(ConversationCreateCommand command) {
        UUID userId = command.userId();
        UUID withUserId = command.withUserId();
        if (userId.equals(withUserId)) {
            throw new MoplException(ConversationErrorCode.SELF_CONVERSATION_NOT_ALLOWED,
                Map.of("withUserId", withUserId));
        }
        List<UserConversation> participants = findParticipants(userId, withUserId);
        if (participants.isEmpty()) {
            participants = saveConversation(userId, withUserId);
        }
        return toRow(participants, userId);
    }

    public ConversationRow getConversationWith(UUID userId, UUID withUserId) {
        List<UserConversation> participants = findParticipants(userId, withUserId);
        if (participants.isEmpty()) {
            throw new MoplException(ConversationErrorCode.CONVERSATION_NOT_FOUND,
                Map.of("withUserId", withUserId));
        }
        return toRow(participants, userId);
    }

    public ConversationRow getConversation(UUID conversationId, UUID userId) {
        List<UserConversation> participants = userConversationRepository.findAllByConversationId(conversationId);
        if (participants.isEmpty()) {
            throw new MoplException(ConversationErrorCode.CONVERSATION_NOT_FOUND,
                Map.of("conversationId", conversationId));
        }
        if (participants.stream().noneMatch(participant -> participant.belongsTo(userId))) {
            throw new MoplException(ConversationErrorCode.CONVERSATION_ACCESS_DENIED,
                Map.of("conversationId", conversationId));
        }
        return toRow(participants, userId);
    }

    private List<UserConversation> findParticipants(UUID userId, UUID withUserId) {
        return userConversationRepository.findAllByConversationPairKey(Conversation.pairKeyOf(userId, withUserId));
    }

    private List<UserConversation> saveConversation(UUID userId, UUID withUserId) {
        Conversation conversation = saveNewConversation(userId, withUserId);
        return userConversationRepository.saveAll(List.of(
            UserConversation.create(conversation, userId),
            UserConversation.create(conversation, withUserId)));
    }

    private Conversation saveNewConversation(UUID userId, UUID withUserId) {
        try {
            return conversationRepository.saveAndFlush(Conversation.create(userId, withUserId));
        } catch (DataIntegrityViolationException exception) {
            if (isPairKeyDuplicate(exception)) {
                log.warn("동시 요청으로 인한 대화방 중복 발생");
                throw new MoplException(ConversationErrorCode.CONVERSATION_ALREADY_EXISTS,
                    Map.of("withUserId", withUserId), exception);
            }
            throw exception;
        }
    }

    private boolean isPairKeyDuplicate(DataIntegrityViolationException exception) {
        return exception.getCause() instanceof ConstraintViolationException cause
            && Conversation.PAIR_KEY_UNIQUE_CONSTRAINT.equalsIgnoreCase(cause.getConstraintName());
    }

    // 참여자는 항상 나와 상대 두 명이다
    private ConversationRow toRow(List<UserConversation> participants, UUID userId) {
        boolean mineFirst = participants.get(0).belongsTo(userId);
        UserConversation mine = participants.get(mineFirst ? 0 : 1);
        UserConversation other = participants.get(mineFirst ? 1 : 0);
        return conversationMapper.toRow(mine, other.getUserId());
    }
}
