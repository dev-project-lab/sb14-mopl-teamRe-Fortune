package com.sprint.mopl.common.storage;

import java.util.UUID;

import com.sprint.mopl.common.exception.CommonErrorCode;
import com.sprint.mopl.common.exception.MoplException;

public interface ImageStorage {
    default String generateKey(ImageCategory imageCategory, String mimeType) {
        String directory = imageCategory.getDirectory();
        UUID uuid = UUID.randomUUID();
        String extension = toExtension(mimeType);

        return directory + "/" + uuid + "." + extension;
    }

    void upload(String key, byte[] content, String mimeType);

    String toUrl(String key);

    void delete(String key);

    private String toExtension(String mimeType) {
        if (mimeType == null) {
            throw new MoplException(CommonErrorCode.UNSUPPORTED_IMAGE_TYPE);
        }
        return switch (mimeType) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> throw new MoplException(CommonErrorCode.UNSUPPORTED_IMAGE_TYPE);
        };
    }

}
