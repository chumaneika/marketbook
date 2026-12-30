package org.magasbook;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class GatewayRoutes {
    // Keep the existing public probes when Compose isolates Actuator on an internal port.
    @Bean
    @ConditionalOnProperty("management.server.port")
    RouteLocator healthRoutes(RouteLocatorBuilder builder, @Value("${management.server.port}") int port) {
        return builder.routes()
                .route("gateway-health", route -> route.path("/actuator/health", "/actuator/health/liveness",
                        "/actuator/health/readiness").uri("http://127.0.0.1:" + port))
                .build();
    }

    @Bean
    RouteLocator routes(RouteLocatorBuilder routeLocatorBuilder,
            @Value("${services.auth:http://localhost:8084}") String authServiceUrl,
            @Value("${services.user:http://localhost:8081}") String userServiceUrl,
            @Value("${services.order:http://localhost:8082}") String orderServiceUrl,
            @Value("${services.product:http://localhost:8083}") String productServiceUrl,
            @Value("${services.review:http://localhost:8085}") String reviewServiceUrl,
            @Value("${services.notification:http://localhost:8086}") String notificationServiceUrl) {
        return routeLocatorBuilder.routes()
                .route("auth", route -> route.path("/auth/**").uri(authServiceUrl))
                .route("account-role", route -> route.path("/api/v1/users/assign-role/**").uri(authServiceUrl))
                .route("user", route -> route.path("/api/v1/users/**").uri(userServiceUrl))
                .route("order", route -> route.path("/api/v1/orders/**").uri(orderServiceUrl))
                .route("product", route -> route.path("/api/v1/products/**").uri(productServiceUrl))
                .route("review", route -> route.path("/api/v1/review/**").uri(reviewServiceUrl))
                .route("notification", route -> route.path("/api/v1/notifications/**").uri(notificationServiceUrl))
                .route("notification-openapi", route -> route.path("/openapi/notification")
                        .filters(filters -> filters.setPath("/v3/api-docs")).uri(notificationServiceUrl))
                .route("auth-openapi", route -> route.path("/openapi/auth")
                        .filters(filters -> filters.setPath("/v3/api-docs")).uri(authServiceUrl))
                .route("user-openapi", route -> route.path("/openapi/user")
                        .filters(filters -> filters.setPath("/v3/api-docs")).uri(userServiceUrl))
                .route("order-openapi", route -> route.path("/openapi/order")
                        .filters(filters -> filters.setPath("/v3/api-docs")).uri(orderServiceUrl))
                .route("product-openapi", route -> route.path("/openapi/product")
                        .filters(filters -> filters.setPath("/v3/api-docs")).uri(productServiceUrl))
                .route("review-openapi", route -> route.path("/openapi/review")
                        .filters(filters -> filters.setPath("/v3/api-docs")).uri(reviewServiceUrl))
                .build();
    }
}
