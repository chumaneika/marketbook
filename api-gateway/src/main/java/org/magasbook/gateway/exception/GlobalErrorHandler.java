package org.magasbook.gateway.exception;

import java.time.Instant;
import java.util.List;

import org.magasbook.gateway.dto.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.codec.HttpMessageWriter;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.reactive.result.view.ViewResolver;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

@Component
@Order(-2)
class GlobalErrorHandler implements WebExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalErrorHandler.class);
    private final ServerResponse.Context responseContext;

    GlobalErrorHandler(ServerCodecConfigurer codecs) {
        responseContext = new ServerResponse.Context() {
            @Override
            public List<HttpMessageWriter<?>> messageWriters() {
                return codecs.getWriters();
            }

            @Override
            public List<ViewResolver> viewResolvers() {
                return List.of();
            }
        };
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable exception) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(exception);
        }
        var frameworkError = exception instanceof org.springframework.web.ErrorResponse error ? error : null;
        HttpStatusCode status = frameworkError == null ? HttpStatus.INTERNAL_SERVER_ERROR : frameworkError.getStatusCode();
        String path = exchange.getRequest().getPath().value();
        if (status.is5xxServerError()) {
            LOG.error("Gateway request failed for {}", path, exception);
        }
        String code = switch (status.value()) {
            case 400 -> "INVALID_REQUEST";
            case 404 -> "NOT_FOUND";
            case 500 -> "INTERNAL_ERROR";
            default -> "HTTP_" + status.value();
        };
        String message = switch (status.value()) {
            case 400 -> "Invalid request";
            case 404 -> "Resource not found";
            case 500 -> "Internal server error";
            default -> status.is5xxServerError() ? "Internal server error" : "Request could not be completed";
        };
        return ServerResponse.status(status)
                .headers(headers -> {
                    if (frameworkError != null) {
                        headers.putAll(frameworkError.getHeaders());
                    }
                })
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ErrorResponse(Instant.now(), status.value(), code, message, path))
                .flatMap(response -> response.writeTo(exchange, responseContext));
    }
}
