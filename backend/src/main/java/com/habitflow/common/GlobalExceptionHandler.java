package com.habitflow.common;

import com.habitflow.api.ApiDtos;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiDtos.ApiError> validation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        List<ApiDtos.FieldError> fields = exception.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError).toList();
        return error(HttpStatus.BAD_REQUEST, "Validation failed", fields, request);
    }

    @ExceptionHandler(DomainExceptions.InvalidRequest.class)
    public ResponseEntity<ApiDtos.ApiError> invalidRequest(DomainExceptions.InvalidRequest exception, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, exception.getMessage(), List.of(), request);
    }

    @ExceptionHandler(DomainExceptions.InvalidCredentials.class)
    public ResponseEntity<ApiDtos.ApiError> invalidCredentials(DomainExceptions.InvalidCredentials exception, HttpServletRequest request) {
        return error(HttpStatus.UNAUTHORIZED, exception.getMessage(), List.of(), request);
    }

    @ExceptionHandler(DomainExceptions.NotFound.class)
    public ResponseEntity<ApiDtos.ApiError> notFound(DomainExceptions.NotFound exception, HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, exception.getMessage(), List.of(), request);
    }

    @ExceptionHandler(DomainExceptions.Conflict.class)
    public ResponseEntity<ApiDtos.ApiError> conflict(DomainExceptions.Conflict exception, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, exception.getMessage(), List.of(), request);
    }

    @ExceptionHandler({DateTimeParseException.class, IllegalArgumentException.class})
    public ResponseEntity<ApiDtos.ApiError> malformedRequest(RuntimeException exception, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "The request contains an invalid value", List.of(), request);
    }

    private ApiDtos.FieldError toFieldError(FieldError error) {
        return new ApiDtos.FieldError(error.getField(), error.getDefaultMessage());
    }

    private ResponseEntity<ApiDtos.ApiError> error(HttpStatus status, String message, List<ApiDtos.FieldError> fields,
                                                    HttpServletRequest request) {
        ApiDtos.ApiError body = new ApiDtos.ApiError(Instant.now().toString(), status.value(), status.getReasonPhrase(), message, fields);
        return ResponseEntity.status(status).body(body);
    }
}
