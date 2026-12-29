package com.sprint.mopl.content.application.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.sprint.mopl.common.storage.ImageCategory;
import com.sprint.mopl.common.storage.ImageStorage;
import com.sprint.mopl.content.application.dto.ContentCreateCommand;
import com.sprint.mopl.content.application.dto.ContentDto;
import com.sprint.mopl.content.application.dto.ContentUpdateCommand;

/**
 * Content 유스케이스의 진입점.
 * ContentService 를 호출해 흐름을 조합한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContentFacade {

    private final ContentService contentService;

    private final ImageStorage imageStorage;

    public ContentDto find(UUID contentId) {
        return contentService.find(contentId);
    }

    public ContentDto create(ContentCreateCommand command, MultipartFile thumbnail) {
        String key = uploadThumbnail(thumbnail);
        try {
            return contentService.create(command, key);
        } catch (RuntimeException exception) {
            deleteQuietly(key);
            throw exception;
        }
    }

    public ContentDto update(UUID contentId, ContentUpdateCommand command, MultipartFile thumbnail) {
        String key = uploadThumbnail(thumbnail);
        try {
            return contentService.update(contentId, command, key);
        } catch (RuntimeException exception) {
            deleteQuietly(key);
            throw exception;
        }
    }

    private String uploadThumbnail(MultipartFile thumbnail) {
        if (thumbnail == null || thumbnail.isEmpty()) {
            return null;
        }
        String mimeType = thumbnail.getContentType();
        String key = imageStorage.generateKey(ImageCategory.CONTENT, mimeType);
        try {
            imageStorage.upload(key, thumbnail.getBytes(), mimeType);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return key;
    }

    private void deleteQuietly(String key) {
        if (key == null) {
            return;
        }
        try {
            imageStorage.delete(key);
        } catch (RuntimeException exception) {
            log.error("썸네일을 지우지 못했습니다. key={}", key, exception);
        }
    }

}
