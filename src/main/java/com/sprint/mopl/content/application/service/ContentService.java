package com.sprint.mopl.content.application.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

import com.sprint.mopl.common.dto.ContentSummary;
import com.sprint.mopl.common.exception.MoplException;
import com.sprint.mopl.common.storage.ImageStorage;
import com.sprint.mopl.content.adapter.out.persistence.ContentRepository;
import com.sprint.mopl.content.adapter.out.persistence.ContentTagRepository;
import com.sprint.mopl.content.application.dto.ContentCreateCommand;
import com.sprint.mopl.content.application.dto.ContentDto;
import com.sprint.mopl.content.application.dto.ContentUpdateCommand;
import com.sprint.mopl.content.application.mapper.ContentMapper;
import com.sprint.mopl.content.application.port.in.ContentReader;
import com.sprint.mopl.content.application.port.in.ContentWriter;
import com.sprint.mopl.content.domain.Content;
import com.sprint.mopl.content.domain.ContentErrorCode;
import com.sprint.mopl.content.domain.ContentTag;

/**
 * Content 도메인 서비스.
 * 입력을 완전한 Content Entity 로 변환하고, Entity 를 기준으로 처리한다.
 *
 * <p>기본 CRUD 는 ContentReader, ContentWriter 를 구현한다.
 * 특정 컬럼만 수정하는 것처럼 기본 CRUD 가 아닌 기능은 Reader, Writer 에 추가하지 않고,
 * application/port/in 에 별도 인터페이스를 만들어 이 서비스에서 구현한다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContentService implements ContentReader, ContentWriter {

    private final ContentRepository contentRepository;
    private final ContentTagRepository contentTagRepository;
    private final ContentMapper contentMapper;
    private final ImageStorage imageStorage;

    @Override
    public ContentSummary getSummary(UUID contentId) {
        ContentSummary summary = getSummaries(Set.of(contentId)).get(contentId);
        if (summary == null) {
            throw new MoplException(ContentErrorCode.CONTENT_NOT_FOUND, Map.of("contentId", contentId));
        }
        return summary;
    }

    @Override
    public Map<UUID, ContentSummary> getSummaries(Set<UUID> contentIds) {
        Map<UUID, List<String>> tags = contentTagRepository.findAllByContentIdInOrderByIdAsc(contentIds).stream()
            .collect(Collectors.groupingBy(tag -> tag.getContent().getId(),
                Collectors.mapping(ContentTag::getTagName, Collectors.toList())));

        return contentRepository.findAllById(contentIds).stream()
            .map(content -> toSummary(content, tags.getOrDefault(content.getId(), List.of())))
            .collect(Collectors.toMap(ContentSummary::id, Function.identity()));
    }

    public ContentDto find(UUID contentId) {
        Content content = contentRepository.findById(contentId)
            .orElseThrow(() -> new MoplException(ContentErrorCode.CONTENT_NOT_FOUND, Map.of("contentId", contentId)));
        List<String> tags = contentTagRepository.findAllByContentIdInOrderByIdAsc(List.of(contentId)).stream()
            .map(ContentTag::getTagName)
            .toList();
        return contentMapper.toDto(content, toThumbnailUrl(content), tags);
    }

    @Transactional
    public ContentDto create(ContentCreateCommand command, String thumbnailKey) {
        Content content = Content.create(command.type(), command.title(), command.description(), thumbnailKey);
        Content saved = contentRepository.save(content);
        List<String> tags = saveTags(saved, command.tags());
        return contentMapper.toDto(saved, toThumbnailUrl(saved), tags);
    }

    @Transactional
    public ContentDto update(UUID contentId, ContentUpdateCommand command, String thumbnailKey) {
        Content content = contentRepository.findByIdForUpdate(contentId)
            .orElseThrow(() -> new MoplException(ContentErrorCode.CONTENT_NOT_FOUND, Map.of("contentId", contentId)));
        content.update(command.title(), command.description());
        if (thumbnailKey != null) {
            content.updateThumbnailKey(thumbnailKey);
        }
        contentTagRepository.deleteAllInBatch(
            contentTagRepository.findAllByContentIdInOrderByIdAsc(List.of(contentId)));
        List<String> tags = saveTags(content, command.tags());
        return contentMapper.toDto(content, toThumbnailUrl(content), tags);
    }

    private List<String> saveTags(Content content, List<String> tagNames) {
        List<String> tags = tagNames.stream().distinct().toList();
        List<ContentTag> contentTags = tags.stream()
            .map(tagName -> ContentTag.create(content, tagName))
            .toList();
        contentTagRepository.saveAll(contentTags);
        return tags;
    }

    private ContentSummary toSummary(Content content, List<String> tags) {
        return contentMapper.toSummary(content, toThumbnailUrl(content), tags);
    }

    private String toThumbnailUrl(Content content) {
        String key = content.getThumbnailKey();
        return key == null ? null : imageStorage.toUrl(key);
    }
}
