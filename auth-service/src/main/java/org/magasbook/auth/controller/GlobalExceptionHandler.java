package org.magasbook.auth.controller;

import java.time.Instant;

import jakarta.servlet.http.HttpServletRequest;
import org.magasbook.auth.dto.response.ErrorResponse;
import org.magasbook.auth.exception.InvalidRequestException;
import org.magasbook.auth.exception.PhoneAlreadyRegisteredException;
import org.magasbook.auth.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.ConversionNotSupportedException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({
            InvalidRequestException.class, MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class, ServletRequestBindingException.class,
            TypeMismatchException.class, MissingServletRequestPartException.class
    })
    ResponseEntity<ErrorResponse> handleBadRequest(HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Invalid request", request);
    }

    @ExceptionHandler({
            ResourceNotFoundException.class, NoHandlerFoundException.class, NoResourceFoundException.class
    })
    ResponseEntity<ErrorResponse> handleNotFound(HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "NOT_FOUND", "Resource not found", request);
    }

    @ExceptionHandler(PhoneAlreadyRegisteredException.class)
    ResponseEntity<ErrorResponse> handleConflict(PhoneAlreadyRegisteredException exception, HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, "CONFLICT", exception.getMessage(), request);
    }

    @ExceptionHandler({Exception.class, ConversionNotSupportedException.class})
    ResponseEntity<ErrorResponse> handleInternalServerError(Exception exception, HttpServletRequest request)
            throws Exception {
        if (exception instanceof AccessDeniedException || exception instanceof AuthenticationException) {
            throw exception;
        }
        if (exception instanceof org.springframework.web.ErrorResponse error
                && !error.getStatusCode().isSameCodeAs(HttpStatus.INTERNAL_SERVER_ERROR)) {
            HttpStatusCode status = error.getStatusCode();
            if (status.isSameCodeAs(HttpStatus.UNAUTHORIZED)) {
                String message = exception instanceof ResponseStatusException failure && failure.getReason() != null
                        ? failure.getReason() : "Authentication required";
                return response(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message, request);
            }
            if (status.is5xxServerError()) {
                LOG.error("Request failed for {}", request.getRequestURI(), exception);
            }
            String message = status.is5xxServerError() ? "Internal server error" : "Request could not be completed";
            var body = new ErrorResponse(Instant.now(), status.value(), "HTTP_" + status.value(),
                    message, request.getRequestURI());
            return ResponseEntity.status(status).headers(error.getHeaders()).body(body);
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
