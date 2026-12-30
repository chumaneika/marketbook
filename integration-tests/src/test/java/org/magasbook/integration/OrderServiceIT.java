package org.magasbook.integration;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.ObjectNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderServiceIT extends MarketITSupport {
    private static final String CART = ORDERS + "/cart";

    @Test
    void expirationOnlyCancelsPendingAfter24HoursAndReturnsReservedCopies() {
        var admin = admin();
        var buyer = customer().api();
        String book = createBook(admin, 5);
        String expired = checkout(buyer, book);
        String recent = checkout(buyer, book);
        String confirmed = checkout(buyer, book);
        String reservationPath = PRODUCTS + "/reservations/" + expired;
        admin.put(reservationPath, List.of(reservation(book, 1)), 204);
        admin.put(ORDERS + "/admin/" + confirmed + "/confirm", null, 204);
        assertEquals(4, admin.get(PRODUCTS + "/" + book).get("quantity").asInt());

        var orders = market.database("order_db");
        assertEquals(3, orders.update("""
                UPDATE orders SET placed_at = now() - CASE WHEN uuid = ? THEN interval '23 hours'
                    ELSE interval '24 hours' END
                WHERE uuid IN (?, ?, ?)
                """, UUID.fromString(recent), UUID.fromString(expired), UUID.fromString(recent), UUID.fromString(confirmed)));
        eventually("expired order cancelled with its history intact").untilAsserted(() -> {
            var order = buyer.get(ORDERS + "/" + expired);
            assertEquals("CANCELLED", order.get("status").asString());
            assertEquals(PRICE, order.get("cost").asInt());
            assertEquals(book, order.get("items").get(0).get("productId").asString());
        });
        eventually("catalog releases the reservation").untilAsserted(() ->
                assertEquals(5, admin.get(PRODUCTS + "/" + book).get("quantity").asInt()));
        admin.put(reservationPath + "/release", null, 204);
        assertEquals(5, admin.get(PRODUCTS + "/" + book).get("quantity").asInt());
        assertEquals("PENDING", buyer.get(ORDERS + "/" + recent).get("status").asString());
        assertEquals("CONFIRMED", buyer.get(ORDERS + "/" + confirmed).get("status").asString());
    }

    @Test
    void checkoutCommitsNewPricesButRequiresConfirmationBeforePlacingOrder() {
        var admin = admin();
        var buyer = customer().api();
        String book = createBook(admin, 3);
        var cart = buyer.post(CART + "/items", Map.of("productId", book, "quantity", 2), 200);
        String path = ORDERS + "/" + cart.get("id").asString() + "/checkout";
        changePrice(admin, book, PRICE + 100);
        assertEquals("PRICE_CHANGED", buyer.put(path, null, 409).get("code").asString());
        assertTrue(buyer.get(ORDERS).get("content").isEmpty());
        assertEquals(2 * (PRICE + 100), buyer.get(CART).get("cost").asInt());
        var order = buyer.put(path, null, 200);
        assertEquals("PENDING", order.get("status").asString());
        assertEquals(PRICE + 100, order.get("items").get(0).get("price").asInt());
        assertEquals(2 * (PRICE + 100), order.get("cost").asInt());
    }

    private void changePrice(Api admin, String id, int price) {
        var edit = (ObjectNode) admin.get(PRODUCTS + "/" + id);
        edit.remove("status");
        edit.remove("createdAt");
        edit.put("price", price);
        admin.put(PRODUCTS + "/update-product", edit, 200);
    }

    @Test
    void cartMergesItemsRecalculatesTotalsAndRejectsAnEmptyCheckout() {
        var buyer = customer().api();
        String book = createBook(admin(), 8);
        var addition = Map.of("productId", book, "quantity", 2);
        buyer.post(CART + "/items", addition, 200);
        var cart = buyer.post(CART + "/items", addition, 200);
        String orderId = cart.get("id").asString();
        String itemId = cart.get("items").get(0).get("id").asString();
        String items = CART + "/" + orderId + "/items";
        assertEquals(1, cart.get("items").size());
        assertEquals(PRICE * 4, cart.get("cost").asInt());

        buyer.put(items, Map.of("itemId", itemId, "quantity", 3), 200);
        assertEquals(PRICE * 3, buyer.get(CART).get("cost").asInt());
        buyer.delete(items + "/" + itemId, 200);
        assertEquals(0, buyer.get(CART).get("cost").asInt());
        buyer.put(ORDERS + "/" + orderId + "/checkout", null, 400);
        assertTrue(buyer.get(ORDERS).get("content").isEmpty());
    }

    @Test
    void onlyOwnerCanReadOrCancelAndInvalidTransitionsDoNotAdvanceOrder() {
        var admin = admin();
        var buyer = customer().api();
        String id = checkout(buyer, createBook(admin, 3));
        String order = ORDERS + "/" + id;
        var stranger = customer().api();
        stranger.request("GET", order, null, 404);
        stranger.put(order + "/cancel", null, 404);
        buyer.put(ORDERS + "/admin/" + id + "/confirm", null, 403);
        admin.put(ORDERS + "/admin/" + id + "/complete", null, 400);
        assertEquals("PENDING", buyer.get(order).get("status").asString());

        buyer.put(order + "/cancel", null, 204);
        buyer.put(order + "/cancel", null, 400);
        admin.put(ORDERS + "/admin/" + id + "/confirm", null, 400);
        assertEquals("CANCELLED", buyer.get(ORDERS).get("content").get(0).get("status").asString());
    }

    @Test
    void completedOrderCanBeRepeatedWithoutChangingTheOriginal() {
        var admin = admin();
        var account = customer();
        var buyer = account.api();
        String book = createBook(admin, 3);
        String id = checkout(buyer, book);
        String path = ORDERS + "/" + id;
        var pending = admin.get(ORDERS + "/admin/" + id + "?userId=" + account.id());
        assertEquals("PENDING", pending.get("status").asString());
        assertFalse(pending.get("placedAt").isNull());
        buyer.post(path + "/repeat", null, 400);
        fulfill(admin, id, book);
        var original = buyer.get(path);
        assertEquals("COMPLETED", original.get("status").asString());
        buyer.put(path + "/cancel", null, 400);
        changePrice(admin, book, PRICE - 100);
        var repeated = buyer.post(path + "/repeat", null, 200);
        assertNotEquals(id, repeated.get("id").asString());
        assertEquals(book, repeated.get("items").get(0).get("productId").asString());
        assertEquals(PRICE - 100, repeated.get("cost").asInt());
        changePrice(admin, book, PRICE + 50);
        var merged = buyer.post(path + "/repeat", null, 200);
        assertEquals(2 * (PRICE + 50), merged.get("cost").asInt());
        admin.delete(PRODUCTS + "/delete-product?id=" + book + "&status=ARCHIVED", 204);
        buyer.post(path + "/repeat", null, 400);
        buyer.put(ORDERS + "/" + merged.get("id").asString() + "/checkout", null, 400);
        assertEquals(merged, buyer.get(CART));
        assertEquals(original, buyer.get(path));
    }

    @Test
    void stockEventsDisableCartItemsUntilTheBuyerRestoresTheQuantity() {
        var admin = admin();
        var buyer = customer().api();
        String book = createBook(admin, 1);
        var cart = buyer.post(CART + "/items", Map.of("productId", book, "quantity", 1), 200);
        String id = cart.get("id").asString();
        String reservationPath = PRODUCTS + "/reservations/" + UUID.randomUUID();
        admin.put(reservationPath, List.of(reservation(book, 1)), 204);
        eventually("product.out-of-stock updates the cart").untilAsserted(() -> {
            var current = buyer.get(CART);
            assertEquals(0, current.get("cost").asInt());
            assertFalse(current.get("items").get(0).get("available").asBoolean());
        });
        buyer.put(ORDERS + "/" + id + "/checkout", null, 400);

        admin.put(reservationPath + "/release", null, 204);
        eventually("product.back-in-stock restores availability").untilAsserted(() ->
                assertTrue(buyer.get(CART).get("items").get(0).get("available").asBoolean()));
        buyer.put(ORDERS + "/" + id + "/checkout", null, 400);
        String item = cart.get("items").get(0).get("id").asString();
        buyer.put(CART + "/" + id + "/items", Map.of("itemId", item, "quantity", 1), 200);
        buyer.put(ORDERS + "/" + id + "/checkout", null, 200);
    }
}
