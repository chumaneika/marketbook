package org.magasbook.integration;

import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class AuthServiceIT extends MarketITSupport {
    @Test
    void refreshRotatesTokenAndLogoutRevokesOnlyTheCurrentSession() {
        var account = customer();
        var credentials = Map.of("numberPhone", account.phone(), "password", PASSWORD);
        guest.post("/auth/register", credentials, 409);
        var second = authenticated(guest.post("/auth/login", credentials, 200));
        var sessions = second.get("/auth/sessions");
        assertEquals(2, sessions.size());
        assertEquals(1, sessions.valueStream().filter(s -> s.get("current").asBoolean()).count());

        var refresh = Map.of("refreshToken", account.refreshToken());
        var rotated = guest.post("/auth/refresh", refresh, 200);
        assertNotEquals(account.refreshToken(), rotated.get("refreshToken").asString());
        guest.post("/auth/refresh", refresh, 401);
        authenticated(rotated).post("/auth/logout", null, 204);
        account.api().request("GET", "/auth/sessions", null, 401);
        guest.post("/auth/refresh", Map.of("refreshToken", rotated.get("refreshToken").asString()), 401);
        assertEquals(1, second.get("/auth/sessions").size());
    }

    @Test
    void logoutAllAndPasswordChangeInvalidateOtherDevices() {
        var account = customer();
        var credentials = Map.of("numberPhone", account.phone(), "password", PASSWORD);
        var second = authenticated(guest.post("/auth/login", credentials, 200));
        account.api().post("/auth/logout-all", null, 204);
        second.request("GET", "/auth/sessions", null, 401);
        guest.post("/auth/refresh", Map.of("refreshToken", account.refreshToken()), 401);

        var first = authenticated(guest.post("/auth/login", credentials, 200));
        var other = authenticated(guest.post("/auth/login", credentials, 200));
        String change = "/auth/change-password";
        first.put(change, Map.of("currentPassword", "incorrect", "newPassword", "updated-password"), 403);
        first.put(change, Map.of("currentPassword", PASSWORD, "newPassword", "updated-password"), 204);
        other.request("GET", "/auth/sessions", null, 401);
        guest.post("/auth/login", credentials, 401);
        guest.post("/auth/login", Map.of("numberPhone", account.phone(), "password", "updated-password"), 200);
    }

    @Test
    void blockingPreventsLoginAndUnblockingDoesNotRestoreRevokedTokens() {
        var admin = register("ADMIN");
        var account = customer();
        String path = "/auth/accounts/" + account.id();
        var credentials = Map.of("numberPhone", account.phone(), "password", PASSWORD);
        account.api().put("/auth/accounts/" + admin.id() + "/block", null, 403);
        admin.api().put("/auth/accounts/" + admin.id() + "/block", null, 403);
        admin.api().put(path + "/block", null, 204);
        guest.post("/auth/login", credentials, 401);
        account.api().request("GET", NOTIFICATIONS, null, 401);
        admin.api().put(path + "/unblock", null, 204);
        guest.post("/auth/refresh", Map.of("refreshToken", account.refreshToken()), 401);
        account.api().request("GET", NOTIFICATIONS, null, 401);
        guest.post("/auth/login", credentials, 200);
    }

    @Test
    void verifiedEmailReceivesSingleUseResetTokenAndResetRevokesSessions() {
        var account = customer();
        String address = account.id() + "@example.test";
        String verify = "/auth/recovery-email/verify";
        account.api().post("/auth/recovery-email", Map.of("email", address, "currentPassword", PASSWORD), 202);
        String code = codeFromEmail(address, "Подтверждение почты");
        customer().api().post(verify, Map.of("token", code), 400);
        account.api().post(verify, Map.of("token", code), 204);
        account.api().post(verify, Map.of("token", code), 400);

        guest.post("/auth/request-password-reset", Map.of("numberPhone", account.phone()), 202);
        String reset = codeFromEmail(address, "Сброс пароля");
        var request = Map.of("token", reset, "newPassword", "after-reset");
        guest.post("/auth/reset-password", request, 204);
        guest.post("/auth/reset-password", request, 400);
        account.api().request("GET", "/auth/sessions", null, 401);
        guest.post("/auth/refresh", Map.of("refreshToken", account.refreshToken()), 401);
        guest.post("/auth/login", Map.of("numberPhone", account.phone(), "password", PASSWORD), 401);
        guest.post("/auth/login", Map.of("numberPhone", account.phone(), "password", "after-reset"), 200);
    }

    private String codeFromEmail(String address, String subject) {
        return receivedEmail(address, subject).lines().toList().getLast();
    }
}
