package org.magasbook.user.controller;

import java.time.Instant;

import jakarta.servlet.http.HttpServletRequest;
import org.magasbook.user.dto.response.ErrorResponse;
import org.magasbook.user.exception.ProfileDataAlreadyExistsException;
import org.magasbook.user.exception.ProfileNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.ConversionNotSupportedException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class, ServletRequestBindingException.class,
            TypeMismatchException.class, MissingServletRequestPartException.class
    })
    ResponseEntity<ErrorResponse> handleBadRequest(HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Invalid request", request);
    }

    @ExceptionHandler({
            ProfileNotFoundException.class, NoHandlerFoundException.class, NoResourceFoundException.class
    })
    ResponseEntity<ErrorResponse> handleNotFound(HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "NOT_FOUND", "Resource not found", request);
    }

    @ExceptionHandler(ProfileDataAlreadyExistsException.class)
    ResponseEntity<ErrorResponse> handleConflict(ProfileDataAlreadyExistsException exception, HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, "CONFLICT", exception.getMessage(), request);
    }

    @ExceptionHandler({Exception.class, ConversionNotSupportedException.class})
    ResponseEntity<ErrorResponse> handleInternalServerError(Exception exception, HttpServletRequest request)
            throws Exception {
        if (exception instanceof AccessDeniedException || exception instanceof AuthenticationException
                || exception instanceof org.springframework.web.ErrorResponse) {
            throw exception;
        }
        LOG.error("Request failed for {}", request.getRequestURI(), exception);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Internal server error", request);
    }

    private ResponseEntity<ErrorResponse> response(HttpStatus status, String code, String message,
            HttpServletRequest request) {
        var body = new ErrorResponse(Instant.now(), status.value(), code, message, request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
