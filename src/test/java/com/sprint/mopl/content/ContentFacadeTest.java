package com.sprint.mopl.content;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.sprint.mopl.common.dto.ContentType;
import com.sprint.mopl.common.storage.ImageCategory;
import com.sprint.mopl.common.storage.ImageStorage;
import com.sprint.mopl.content.application.dto.ContentCreateCommand;
import com.sprint.mopl.content.application.dto.ContentUpdateCommand;
import com.sprint.mopl.content.application.service.ContentFacade;
import com.sprint.mopl.content.application.service.ContentService;

@ExtendWith(MockitoExtension.class)
class ContentFacadeTest {

    private static final String KEY = "contents/a.png";

    private final ContentCreateCommand command =
        new ContentCreateCommand(ContentType.MOVIE, "제목", "설명", List.of());
    private final MockMultipartFile thumbnail =
        new MockMultipartFile("thumbnail", "a.png", "image/png", new byte[] {1});
    private final RuntimeException saveFailure = new IllegalStateException("저장 실패");

    @Mock
    private ContentService contentService;

    @Mock
    private ImageStorage imageStorage;

    @InjectMocks
    private ContentFacade contentFacade;

    @Test
    @DisplayName("콘텐츠 저장에 실패하면 올린 썸네일을 지우고 원래 예외를 던진다")
    void createDeletesThumbnailWhenSaveFails() {
        given(imageStorage.generateKey(ImageCategory.CONTENT, "image/png")).willReturn(KEY);
        given(contentService.create(command, KEY)).willThrow(saveFailure);

        assertThatThrownBy(() -> contentFacade.create(command, thumbnail)).isSameAs(saveFailure);

        verify(imageStorage).delete(KEY);
    }

    @Test
    @DisplayName("썸네일 삭제까지 실패해도 원래 예외를 던진다")
    void createKeepsOriginalExceptionWhenDeleteFails() {
        given(imageStorage.generateKey(ImageCategory.CONTENT, "image/png")).willReturn(KEY);
        given(contentService.create(command, KEY)).willThrow(saveFailure);
        willThrow(new IllegalStateException("삭제 실패")).given(imageStorage).delete(KEY);

        assertThatThrownBy(() -> contentFacade.create(command, thumbnail)).isSameAs(saveFailure);
    }

    @Test
    @DisplayName("썸네일이 없으면 저장에 실패해도 삭제를 시도하지 않는다")
    void createDoesNotDeleteWithoutThumbnail() {
        given(contentService.create(command, null)).willThrow(saveFailure);

        assertThatThrownBy(() -> contentFacade.create(command, null)).isSameAs(saveFailure);

        verify(imageStorage, never()).delete(any());
    }

    @Test
    @DisplayName("콘텐츠 수정에 실패하면 새로 올린 썸네일을 지우고 원래 예외를 던진다")
    void updateDeletesNewThumbnailWhenUpdateFails() {
        UUID contentId = UUID.randomUUID();
        ContentUpdateCommand updateCommand = new ContentUpdateCommand("제목", "설명", List.of());
        given(imageStorage.generateKey(ImageCategory.CONTENT, "image/png")).willReturn(KEY);
        given(contentService.update(contentId, updateCommand, KEY)).willThrow(saveFailure);

        assertThatThrownBy(() -> contentFacade.update(contentId, updateCommand, thumbnail)).isSameAs(saveFailure);

        verify(imageStorage).delete(KEY);
    }
}
