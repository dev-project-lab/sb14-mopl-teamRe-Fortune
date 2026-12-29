package com.sprint.mopl.common.storage;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.sprint.mopl.common.exception.CommonErrorCode;
import com.sprint.mopl.common.exception.MoplException;

class ImageStorageTest {

    private final ImageStorage imageStorage = mock(ImageStorage.class, CALLS_REAL_METHODS);

    @Test
    @DisplayName("콘텐츠 이미지 키는 contents 폴더와 확장자를 가진다")
    void generateContentKey() {
        // given & when
        String key = imageStorage.generateKey(ImageCategory.CONTENT, "image/png");

        // then
        assertThat(key).startsWith("contents/").endsWith(".png");
    }

    @Test
    @DisplayName("같은 값으로 두 번 불러도 키가 다르다")
    void generateUniqueKey() {
        // given & when
        String key = imageStorage.generateKey(ImageCategory.CONTENT, "image/png");
        String secondKey = imageStorage.generateKey(ImageCategory.CONTENT, "image/png");

        // then
        assertThat(key).isNotEqualTo(secondKey);
    }

    @Test
    @DisplayName("허용하지 않는 형식이면 예외가 난다")
    void unsupportedTypeFails() {
        assertThatThrownBy(() -> imageStorage.generateKey(ImageCategory.CONTENT, "image/svg+xml"))
            .isInstanceOf(MoplException.class)
            .extracting("errorCode")
            .isEqualTo(CommonErrorCode.UNSUPPORTED_IMAGE_TYPE);
    }

    @Test
    @DisplayName("null 이면 예외가 난다")
    void nullTypeFails() {
        assertThatThrownBy(() -> imageStorage.generateKey(ImageCategory.CONTENT, null))
            .isInstanceOf(MoplException.class)
            .extracting("errorCode")
            .isEqualTo(CommonErrorCode.UNSUPPORTED_IMAGE_TYPE);
    }
}
