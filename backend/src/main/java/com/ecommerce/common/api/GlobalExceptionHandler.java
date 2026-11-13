package com.ecommerce.common.api;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.ecommerce.common.exception.BusinessException;
import com.ecommerce.common.exception.ConflictException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.common.exception.UnauthorizedException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.dao.DataIntegrityViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final MessageSource messageSource;

    public GlobalExceptionHandler(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fieldError.getField(), resolve(fieldError.getDefaultMessage(), "validation.invalid"));
        }
        return response(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR,
                resolve("validation.failed", "validation.failed"), errors);
    }

    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class})
    public ResponseEntity<ApiResponse<Map<String, String>>> handleConstraintValidation(Exception exception) {
        return response(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR,
                resolve("validation.failed", "validation.failed"),
                Map.of("request", resolve("validation.invalid", "validation.invalid")));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleMalformedRequest(HttpMessageNotReadableException exception) {
        return response(HttpStatus.BAD_REQUEST, ErrorCode.MALFORMED_REQUEST,
                resolve("request.malformed", "request.malformed"), null);
    }

    @ExceptionHandler({ResourceNotFoundException.class, NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiResponse<Void>> handleNotFound(Exception exception) {
        String key = exception instanceof ResourceNotFoundException resource
                ? resource.getMessageKey() : "resource.notFound";
        return response(HttpStatus.NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND, resolve(key, "resource.notFound"), null);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleConflict(ConflictException exception) {
        return response(HttpStatus.CONFLICT, ErrorCode.CONFLICT,
                resolve(exception.getMessageKey(), "conflict"), null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataConflict(DataIntegrityViolationException exception) {
        return response(HttpStatus.CONFLICT, ErrorCode.CONFLICT,
                resolve("conflict", "conflict"), null);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnauthorized(UnauthorizedException exception) {
        return response(HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED,
                resolve(exception.getMessageKey(), "auth.unauthorized"), null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException exception) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean anonymous = authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken;
        if (anonymous) {
            return response(HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED,
                    resolve("auth.unauthorized", "auth.unauthorized"), null);
        }
        return response(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN,
                resolve("auth.forbidden", "auth.forbidden"), null);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException exception) {
        return response(HttpStatus.UNPROCESSABLE_ENTITY, ErrorCode.BUSINESS_ERROR,
                resolve(exception.getMessageKey(), "business.error"), null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR,
                resolve("error.internal", "error.internal"), null);
    }

    private <T> ResponseEntity<ApiResponse<T>> response(HttpStatus status, ErrorCode code, String message, T data) {
        return ResponseEntity.status(status).body(ApiResponse.error(code.name(), message, data));
    }

    private String resolve(String key, String fallbackKey) {
        Locale locale = LocaleContextHolder.getLocale();
        String messageKey = key == null || key.isBlank() ? fallbackKey : key;
        return messageSource.getMessage(messageKey, null, messageKey, locale);
    }
}
