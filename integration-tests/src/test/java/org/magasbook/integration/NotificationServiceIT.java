package org.magasbook.integration;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationServiceIT extends MarketITSupport {
    @Test
    void registrationWaitsForContactsAndDeliversOnlyToEnabledChannels() {
        var owner = customer();
        var api = owner.api();
        eventually("registration notification without contacts").untilAsserted(() ->
                assertEquals(List.of("ACCOUNT_REGISTERED"), types(api)));
        String email = owner.id() + "@example.test";
        api.post(USERS + "/create", Map.of("fullname", Map.of("name", "Anna", "surname", "Smith"),
                "nickname", "anna" + owner.phone().substring(1), "age", 24,
                "email", email, "telegramChatId", 12345L), 200);

        assertTrue(receivedEmail(email, "Регистрация завершена").contains("Ваш аккаунт создан"));
        var database = market.database("notification_db");
        String deliveries = """
                SELECT d.channel || ':' || d.status
                FROM notification_deliveries d JOIN notifications n ON n.id = d.notification_id
                WHERE n.user_uuid = ? AND n.type = 'ACCOUNT_REGISTERED' ORDER BY d.channel
                """;
        eventually("one delivery per channel").untilAsserted(() ->
                assertEquals(List.of("EMAIL:SENT", "TELEGRAM:PENDING"),
                        database.queryForList(deliveries, String.class, owner.id())));

        api.delete(USERS + "/me", 204);
        eventually("profile deletion cancels pending deliveries").untilAsserted(() ->
                assertEquals(List.of("EMAIL:SENT", "TELEGRAM:CANCELLED"),
                        database.queryForList(deliveries, String.class, owner.id())));
    }

    @Test
    void historyContainsOnlyTheBuyersOrderEventsIncludingCancellation() {
        var admin = admin();
        var buyer = customer().api();
        String book = createBook(admin, 3);
        String completed = checkout(buyer, book);
        fulfill(admin, completed, book);
        String cancelled = checkout(buyer, book);
        buyer.put(ORDERS + "/" + cancelled + "/cancel", null, 204);

        // Different topics can arrive in any order.
        eventually("five order statuses, with two distinct orders created").untilAsserted(() ->
                assertEquals(List.of("ACCOUNT_REGISTERED", "ORDER_CANCELLED", "ORDER_COMPLETED",
                        "ORDER_CONFIRMED", "ORDER_CREATED", "ORDER_CREATED", "ORDER_READY_FOR_PICKUP"), types(buyer)));
        assertEquals(List.of("ACCOUNT_REGISTERED"), types(admin));
        assertEquals(1, buyer.get(NOTIFICATIONS + "?size=1").get("content").size());
        buyer.request("GET", NOTIFICATIONS + "?size=101", null, 400);
    }

    @Test
    void restockConsumesEachSubscriptionOnceAndHonorsUnsubscribe() {
        var admin = admin();
        var first = customer().api();
        var second = customer().api();
        String book = createBook(admin, 1);
        String path = PRODUCTS + "/reservations/" + UUID.randomUUID();
        admin.put(path, List.of(reservation(book, 1)), 204);
        String subscriptions = NOTIFICATIONS + "/subscriptions";
        String subscription = subscriptions + "/" + book;
        for (var user : List.of(first, first, second, admin)) {
            user.put(subscription, null, 204);
        }
        admin.delete(subscription, 204);
        assertEquals(Api.JSON.valueToTree(List.of(book)), first.get(subscriptions));
        assertTrue(admin.get(subscriptions).isEmpty());

        admin.put(path + "/release", null, 204);
        eventually("both subscribers notified on restock").untilAsserted(() -> {
            assertEquals(List.of("ACCOUNT_REGISTERED", "PRODUCT_BACK_IN_STOCK"), types(first));
            assertEquals(List.of("ACCOUNT_REGISTERED", "PRODUCT_BACK_IN_STOCK"), types(second));
        });
        assertTrue(first.get(subscriptions).isEmpty());
        assertTrue(second.get(subscriptions).isEmpty());
        assertEquals(List.of("ACCOUNT_REGISTERED"), types(admin));

        String again = PRODUCTS + "/reservations/" + UUID.randomUUID();
        admin.put(again, List.of(reservation(book, 1)), 204);
        first.put(subscription, null, 204);
        admin.put(again + "/release", null, 204);
        eventually("new subscription receives the next restock").untilAsserted(() ->
                assertEquals(List.of("ACCOUNT_REGISTERED", "PRODUCT_BACK_IN_STOCK", "PRODUCT_BACK_IN_STOCK"),
                        types(first)));
        assertEquals(List.of("ACCOUNT_REGISTERED", "PRODUCT_BACK_IN_STOCK"), types(second));
    }

    private List<String> types(Api user) {
        return user.get(NOTIFICATIONS).get("content").valueStream()
                .map(item -> item.get("type").asString()).sorted().toList();
    }
}
