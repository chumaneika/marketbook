package org.magasbook.integration;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GatewayIT extends MarketITSupport {
    @Test
    void exposesEachServicesOwnOpenApiDocument() {
        var operations = Map.of("auth", "/auth/login", "user", "/api/v1/users/me",
                "product", "/api/v1/products", "order", "/api/v1/orders/cart",
                "review", "/api/v1/review/me", "notification", "/api/v1/notifications");
        operations.forEach((service, path) -> {
            var spec = guest.get("/openapi/" + service);
            assertTrue(spec.get("paths").has(path), service + " must expose " + path);
        });
    }

    @Test
    void everyApplicationExposesHealthProbesWithoutCredentials() {
        for (String application : List.of("api-gateway", "auth-service", "user-service", "product-service",
                "order-service", "review-service", "notification-service")) {
            var client = new Api(market.url(application), null);
            for (String probe : List.of("/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness")) {
                var result = client.get(probe);
                assertEquals("UP", result.get("status").asString(), application + probe);
                assertTrue(result.properties().stream().allMatch(field ->
                        field.getKey().equals("status") || field.getKey().equals("groups")), application + probe);
            }
        }
    }

    @Test
    void rejectsMissingOrInvalidTokensOnBusinessRoutes() {
        guest.request("GET", "/api/v1/users/me", null, 401);
        guest.request("GET", "/api/v1/notifications", null, 401);
        new Api(market.url("api-gateway"), "invalid").request("GET", "/api/v1/orders/cart", null, 401);
    }

    @Test
    void routesRoleChangesToAuthButNeverExposesInternalIntrospection() {
        var senior = register("SENIOR_ADMIN");
        var buyer = customer();
        senior.api().post("/internal/tokens/introspect", Map.of(), 403);
        String path = USERS + "/assign-role/" + senior.id() + "/" + buyer.id();
        buyer.api().put(path + "?role=ADMIN", null, 403);
        senior.api().put(path, null, 400);
        senior.api().put(path + "?role=SENIOR_ADMIN", null, 400);
        senior.api().put(path + "?role=ADMIN", null, 200);
        senior.api().put(path + "?role=ADMIN", null, 200);

        buyer.api().request("GET", "/auth/sessions", null, 401);
        var refreshed = guest.post("/auth/refresh", Map.of("refreshToken", buyer.refreshToken()), 200);
        authenticated(refreshed).post(PRODUCTS + "/categories", Map.of("title", "New admin"), 201);

        senior.api().put(path + "?role=AUTHENTICATED", null, 200);
        senior.api().put(path + "?role=AUTHENTICATED", null, 200);
        authenticated(refreshed).request("GET", "/auth/sessions", null, 401);
        var demoted = guest.post("/auth/refresh", Map.of("refreshToken", refreshed.get("refreshToken").asString()), 200);
        authenticated(demoted).post(PRODUCTS + "/categories", Map.of("title", "Restricted"), 403);
    }
}
