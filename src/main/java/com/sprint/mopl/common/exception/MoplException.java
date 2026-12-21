package com.sprint.mopl.common.exception;

import java.time.Instant;
import java.util.Map;

import lombok.Getter;

@Getter
public class MoplException extends RuntimeException {
    private final Instant timestamp;
    private final ErrorCode errorCode;
    private final Map<String, Object> details;

    protected MoplException(ErrorCode errorCode) {
        this(errorCode, null, null);
    }

    protected MoplException(ErrorCode errorCode, Map<String, Object> details) {
        this(errorCode, details, null);
    }

    protected MoplException(ErrorCode errorCode, Throwable cause) {
        this(errorCode, null, cause);
    }

    protected MoplException(ErrorCode errorCode, Map<String, Object> details, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.timestamp = Instant.now();
        this.errorCode = errorCode;
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }
}
