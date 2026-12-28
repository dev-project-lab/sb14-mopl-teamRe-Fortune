package com.sprint.mopl.common.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 커스텀 예외
    @ExceptionHandler(MoplException.class)
    public ResponseEntity<ErrorResponse> handle(MoplException exception) {
        log.warn("[{}] {}", exception.getErrorCode().name(), exception.getMessage());
        return ResponseEntity
            .status(exception.getErrorCode().getStatus())
            .body(ErrorResponse.builder()
                .timestamp(exception.getTimestamp())
                .exceptionName(exception.getErrorCode().name())
                .message(exception.getMessage())
                .details(exception.getDetails())
                .build());
    }

    // 입력값 검증 1. 필드 - @Valid @RequestBody, @ModelAttribute (MethodArgumentNotValidException 포함)
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handle(BindException exception) {
        Map<String, Object> details = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
            .forEach(error -> details.putIfAbsent(error.getField(), messageOf(error.getDefaultMessage()))); // 같은 필드는 첫 번째 메시지 유지
        return badRequest(exception, "입력값 검증에 실패했습니다.", details);
    }

    // 입력값 검증 2. 파라미터 - @RequestParam, @PathVariable 등에 붙인 제약 (@Min, @NotBlank ...)
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handle(HandlerMethodValidationException exception) {
        Map<String, Object> details = new LinkedHashMap<>();
        exception.getParameterValidationResults().forEach(result -> {
            String name = result.getMethodParameter().getParameterName();
            String message = result.getResolvableErrors().stream()
                .findFirst()
                .map(MessageSourceResolvable::getDefaultMessage)
                .orElse(null);
            details.putIfAbsent(name, messageOf(message));
        });
        return badRequest(exception, "입력값 검증에 실패했습니다.", details);
    }

    // 입력값 검증 3. 컨트롤러 클래스에 @Validated 를 붙인 경우의 파라미터 검증
    // - @Validated 가 있으면 2번(HandlerMethodValidationException) 대신 이 예외가 발생한다.
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handle(ConstraintViolationException exception) {
        Map<String, Object> details = new LinkedHashMap<>();
        exception.getConstraintViolations().forEach(violation -> {
            String path = violation.getPropertyPath().toString();   // 예: "list.page" -> 인자 이름만 사용
            details.putIfAbsent(path.substring(path.lastIndexOf('.') + 1), violation.getMessage());
        });
        return badRequest(exception, "입력값 검증에 실패했습니다.", details);
    }

    // 파라미터 형식 오류 - enum 오타, 숫자 자리에 문자 등
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handle(MethodArgumentTypeMismatchException exception) {
        Map<String, Object> details = Map.of(exception.getName(), "형식이 올바르지 않습니다.");
        return badRequest(exception, "요청 파라미터 형식이 올바르지 않습니다.", details);
    }

    // 필수 쿼리 파라미터 누락
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handle(MissingServletRequestParameterException exception) {
        Map<String, Object> details = Map.of(exception.getParameterName(), "필수 파라미터입니다.");
        return badRequest(exception, "필수 요청 파라미터가 누락되었습니다.", details);
    }

    // 필수 헤더 누락
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handle(MissingRequestHeaderException exception) {
        Map<String, Object> details = Map.of(exception.getHeaderName(), "필수 헤더입니다.");
        return badRequest(exception, "필수 요청 헤더가 누락되었습니다.", details);
    }

    // multipart 파트 누락
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handle(MissingServletRequestPartException exception) {
        Map<String, Object> details = Map.of(exception.getRequestPartName(), "필수 파트입니다.");
        return badRequest(exception, "필수 요청 파트가 누락되었습니다.", details);
    }

    // 요청 본문을 읽을 수 없음 - JSON 문법 오류, enum 값 오류 등 (내부 파싱 메시지는 노출하지 않는다)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST) // Swagger 의 모든 API 에 400 을 표시한다. 400 은 여기 한 곳에만 붙인다
    public ResponseEntity<ErrorResponse> handle(HttpMessageNotReadableException exception) {
        return badRequest(exception, "요청 본문의 형식이 올바르지 않습니다.", null);
    }

    // 지원하지 않는 HTTP 메서드 (예: GET만 있는 URL에 POST 요청)
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handle(HttpRequestMethodNotSupportedException exception) {
        log.warn("[{}] {}", exception.getClass().getSimpleName(), exception.getMessage());
        return ResponseEntity
            .status(HttpStatus.METHOD_NOT_ALLOWED)
            .headers(exception.getHeaders())   // Allow 헤더: 사용할 수 있는 메서드 목록
            .body(ErrorResponse.builder()
                .timestamp(Instant.now())
                .exceptionName(exception.getClass().getSimpleName())
                .message("지원하지 않는 HTTP 메서드입니다.")
                .build());
    }

    // 로그인 실패: 잠긴 계정 (Security)
    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ErrorResponse> handle(LockedException exception) {
        log.warn("[{}] {}", exception.getClass().getSimpleName(), exception.getMessage());
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(ErrorResponse.builder()
                .timestamp(Instant.now())
                .exceptionName(exception.getClass().getSimpleName())
                .message("잠긴 계정입니다. 관리자에게 문의해 주세요.")
                .build());
    }

    // 로그인 실패: 이메일/비밀번호 불일치 등 나머지 인증 예외 (Security)
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handle(AuthenticationException exception) {
        log.warn("[{}] {}", exception.getClass().getSimpleName(), exception.getMessage());
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(ErrorResponse.builder()
                .timestamp(Instant.now())
                .exceptionName(exception.getClass().getSimpleName())
                .message("이메일 또는 비밀번호가 올바르지 않습니다.")
                .build());
    }

    // 알수 없는 예외
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR) // Swagger 의 모든 API 에 500 을 표시한다
    public ResponseEntity<ErrorResponse> handle(Exception exception) {
        log.error("[심각]", exception);

        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse.builder()
                .timestamp(Instant.now())
                .exceptionName(CommonErrorCode.INTERNAL_SERVER_ERROR.name())
                .message(CommonErrorCode.INTERNAL_SERVER_ERROR.getMessage())
                .build());
    }

    private ResponseEntity<ErrorResponse> badRequest(Exception exception, String message, Map<String, Object> details) {
        log.warn("[{}] {} {}", exception.getClass().getSimpleName(), message, details == null ? "" : details);
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse.builder()
                .timestamp(Instant.now())
                .exceptionName(exception.getClass().getSimpleName())
                .message(message)
                .details(details)
                .build());
    }

    private String messageOf(String message) {
        return message != null ? message : "입력값을 확인하세요";
    }
}
