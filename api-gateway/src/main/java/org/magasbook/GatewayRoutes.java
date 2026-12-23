package org.magasbook;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class GatewayRoutes {
    @Bean
    RouteLocator routes(RouteLocatorBuilder builder,
            @Value("${services.auth:http://localhost:8084}") String auth,
            @Value("${services.user:http://localhost:8081}") String user,
            @Value("${services.order:http://localhost:8082}") String order,
            @Value("${services.product:http://localhost:8083}") String product,
            @Value("${services.review:http://localhost:8085}") String review) {
        return builder.routes()
                .route("auth", r -> r.path("/auth/**").uri(auth))
                .route("account-role", r -> r.path("/api/v1/users/assign-role/**").uri(auth))
                .route("user", r -> r.path("/api/v1/users/**").uri(user))
                .route("order", r -> r.path("/api/v1/orders/**").uri(order))
                .route("product", r -> r.path("/api/v1/products/**").uri(product))
                .route("review", r -> r.path("/api/v1/review/**").uri(review))
                .build();
    }
}
