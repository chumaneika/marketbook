package org.magasbook.auth.controller;

import java.time.Instant;

import org.magasbook.auth.dto.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception exception, WebRequest request) throws Exception {
        if (exception instanceof AccessDeniedException || exception instanceof AuthenticationException) {
            throw exception;
        }
        return handleExceptionInternal(exception, null, new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String path = ((ServletWebRequest) request).getRequest().getRequestURI();
        if (status.is5xxServerError()) {
            LOG.error("Request failed for {}", path, exception);
        }
        String code = switch (status.value()) {
            case 400 -> "INVALID_REQUEST";
            case 401 -> "UNAUTHORIZED";
            case 409 -> "CONFLICT";
            case 404 -> "NOT_FOUND";
            case 500 -> "INTERNAL_ERROR";
            default -> "HTTP_" + status.value();
        };
        String message = switch (status.value()) {
            case 400 -> "Invalid request";
            case 401 -> exception instanceof ResponseStatusException e && e.getReason() != null
                    ? e.getReason() : "Authentication required";
            case 409 -> "Phone number already registered";
            case 404 -> "Resource not found";
            case 500 -> "Internal server error";
            default -> status.is5xxServerError() ? "Internal server error" : "Request could not be completed";
        };
        var response = new ErrorResponse(Instant.now(), status.value(), code, message, path);
        return super.handleExceptionInternal(exception, response, headers, status, request);
    }
}
