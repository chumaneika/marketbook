package org.magasbook.integration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserServiceIT extends MarketITSupport {
    private static final String ME = USERS + "/me";

    @Test
    void registrationCreatesDraftAndOnlyOwnerCanFillAndReadIt() {
        var owner = customer();
        awaitDraft(owner.id());

        var fields = profile(owner);
        var created = owner.api().post(USERS + "/create", fields, 200);
        assertEquals(owner.id().toString(), created.get("id").asString());
        assertEquals(created, owner.api().get(ME));
        owner.api().post(USERS + "/create", fields, 409);

        var stranger = customer().api();
        stranger.request("GET", USERS + "/" + owner.id(), null, 403);
        fields.put("id", owner.id());
        fields.put("nickname", "changed");
        stranger.put(USERS + "/update-user", fields, 403);
        assertEquals(created, owner.api().get(ME));
    }

    @Test
    void preferencesFavoritesAndAddressesBelongToOneProfile() {
        var owner = customer();
        var other = customer();
        awaitDraft(owner.id());
        awaitDraft(other.id());
        var api = owner.api();
        api.post(USERS + "/create", profile(owner), 200);
        api.put(ME + "/preferences", Map.of("preferences", List.of("HOBBY", "FICTION", "HOBBY")), 204);
        assertEquals(Api.JSON.valueToTree(List.of("HOBBY", "FICTION")), api.get(ME).get("preferences"));

        String favorites = ME + "/favorites";
        String bookId = UUID.randomUUID().toString();
        api.put(favorites + "/" + bookId, null, 204);
        api.put(favorites + "/" + bookId, null, 204);
        assertEquals(Api.JSON.valueToTree(List.of(bookId)), api.get(favorites));
        assertTrue(other.api().get(favorites).isEmpty());
        api.delete(favorites + "/" + bookId, 204);
        assertTrue(api.get(favorites).isEmpty());
        api.put(favorites + "/" + bookId, null, 204);

        String addresses = ME + "/addresses";
        api.post(addresses, Map.of("city", "City", "street", "Main", "house", ""), 400);
        var address = api.post(addresses, Map.of("city", "City", "street", "Main", "house", "7"), 201);
        other.api().delete(addresses + "/" + address.get("id").asString(), 204);
        assertEquals(address, api.get(addresses).get(0));
        api.delete(ME, 204);
        api.request("GET", ME, null, 404);
        api.post(USERS + "/create", profile(owner), 200);
        assertTrue(api.get(addresses).isEmpty());
        assertTrue(api.get(favorites).isEmpty());
        assertTrue(api.get(ME).get("preferences").isEmpty());
    }

    @Test
    void omittingEmailPreservesItAndExplicitNullRemovesItFromBothServices() {
        var owner = customer();
        var fields = profile(owner);
        String email = owner.id() + "@example.test";
        fields.put("email", email);
        fields.put("telegramChatId", 123456L);
        owner.api().post(USERS + "/create", fields, 200);
        awaitContacts(owner.id(), List.of("EMAIL", "TELEGRAM"));

        fields.put("id", owner.id());
        fields.remove("email");
        fields.put("telegramChatId", null);
        owner.api().put(USERS + "/update-user", fields, 200);
        assertEquals(email, owner.api().get(ME).get("email").asString());
        awaitContacts(owner.id(), List.of("EMAIL"));

        fields.put("email", null);
        owner.api().put(USERS + "/update-user", fields, 200);
        assertTrue(owner.api().get(ME).get("email").isNull());
        awaitContacts(owner.id(), List.of());
    }

    private void awaitDraft(UUID id) {
        var userDb = market.database("user_db");
        eventually("registration consumed by user-service").untilAsserted(() ->
                assertEquals(1, userDb.queryForObject("SELECT count(*) FROM users WHERE uuid = ? AND age IS NULL",
                        Integer.class, id)));
    }

    private void awaitContacts(UUID id, List<String> expected) {
        var notifications = market.database("notification_db");
        eventually("contact snapshot " + expected).untilAsserted(() -> assertEquals(expected,
                notifications.queryForList("""
                        SELECT channel FROM notification_contacts c
                        JOIN notification_recipients r ON r.id = c.recipient_id
                        WHERE r.user_uuid = ? ORDER BY channel
                        """, String.class, id)));
    }

    private Map<String, Object> profile(Account account) {
        return new HashMap<>(Map.of("fullname", Map.of("name", "Ivan", "surname", "Petrov"),
                "nickname", "user" + account.phone().substring(1), "age", 25));
    }
}
