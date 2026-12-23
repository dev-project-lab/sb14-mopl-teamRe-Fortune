package com.sprint.mopl.conversation.application.service;

import org.springframework.stereotype.Service;

import com.sprint.mopl.conversation.application.port.in.ConversationReader;
import com.sprint.mopl.conversation.application.port.in.ConversationWriter;

/**
 * Conversation 도메인 서비스.
 * 입력을 완전한 Conversation Entity 로 변환하고, Entity 를 기준으로 처리한다.
 *
 * <p>기본 CRUD 는 ConversationReader, ConversationWriter 를 구현한다.
 * 특정 컬럼만 수정하는 것처럼 기본 CRUD 가 아닌 기능은 Reader, Writer 에 추가하지 않고,
 * application/port/in 에 별도 인터페이스를 만들어 이 서비스에서 구현한다.
 */
@Service
public class ConversationService implements ConversationReader, ConversationWriter {
}
