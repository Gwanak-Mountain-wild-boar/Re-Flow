package com.a103.backend.common.exception;

import com.a103.backend.auth.service.AuthException;
import com.a103.backend.common.dto.ErrorResponse;
import com.a103.backend.common.dto.ValidationErrorResponse;
import com.a103.backend.region.service.RegionException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AuthException.class)
    public ResponseEntity<?> handleAuthException(AuthException exception) {
        if (exception.getStatus().is4xxClientError() && exception.getStatus().value() == 400) {
            return ResponseEntity.badRequest()
                    .body(new ValidationErrorResponse(exception.getMessage()));
        }

        return ResponseEntity.status(exception.getStatus())
                .body(new ErrorResponse(
                        exception.getStatus().value(),
                        exception.getMessage(),
                        exception.getErrorCode()
                ));
    }

    @ExceptionHandler(RegionException.class)
    public ResponseEntity<ErrorResponse> handleRegionException(RegionException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(new ErrorResponse(
                        exception.getStatus().value(),
                        exception.getMessage(),
                        exception.getErrorCode()
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleMethodArgumentNotValidException(MethodArgumentNotValidException exception) {
        FieldError fieldError = exception.getBindingResult().getFieldError();
        String message = fieldError != null ? fieldError.getDefaultMessage() : "잘못된 요청입니다.";

        return ResponseEntity.badRequest()
                .body(new ValidationErrorResponse(message));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ValidationErrorResponse> handleConstraintViolationException(ConstraintViolationException exception) {
        return ResponseEntity.badRequest()
                .body(new ValidationErrorResponse(exception.getMessage()));
    }
}
