package com.sprint.mopl.content.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import com.sprint.mopl.common.dto.ContentType;

@Converter
public class ContentTypeConverter implements AttributeConverter<ContentType, String> {

    @Override
    public String convertToDatabaseColumn(ContentType type) {
        // TV_SERIES -> tvSeries
        return type == null ? null : type.getValue();
    }

    @Override
    public ContentType convertToEntityAttribute(String value) {
        return value == null ? null : ContentType.from(value);
    }
}
