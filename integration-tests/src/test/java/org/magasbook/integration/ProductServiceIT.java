package org.magasbook.integration;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.ObjectNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductServiceIT extends MarketITSupport {
    @Test
    void catalogReflectsAdminChangesAndFiltersInactiveBooks() {
        var admin = admin();
        var buyer = customer().api();
        buyer.post(PRODUCTS + "/categories", Map.of("title", "Restricted"), 403);
        String id = createBook(admin, 5);
        var book = buyer.get(PRODUCTS + "/" + id);
        String category = book.get("categoryId").asString();
        String query = PRODUCTS + "?categoryId=" + category + "&query=ALICE&inStock=true&sort=price,asc";
        assertEquals(id, buyer.get(query).get("content").get(0).get("id").asString());
        assertTrue(buyer.get(query + "&maxPrice=100").get("content").isEmpty());
        buyer.request("GET", PRODUCTS + "?minPrice=20&maxPrice=10", null, 400);

        String remove = PRODUCTS + "/delete-product?id=" + id + "&status=DELETED";
        buyer.delete(remove, 403);
        admin.delete(remove, 204);
        assertTrue(buyer.get(query).get("content").isEmpty());
    }

    @Test
    void staleProductEditCannotRestoreReservedStock() {
        var admin = admin();
        String id = createBook(admin, 1);
        String update = PRODUCTS + "/update-product";
        var edit = (ObjectNode) admin.get(PRODUCTS + "/" + id);
        edit.remove("status");
        edit.remove("createdAt");
        edit.put("author", "Bob");

        String reservation = PRODUCTS + "/reservations/" + UUID.randomUUID();
        admin.put(reservation, List.of(reservation(id, 1)), 204);
        admin.put(update, edit, 409);
        edit.put("expectedQuantity", 1);
        admin.put(update, edit, 409);
        assertEquals("Alice", admin.get(PRODUCTS + "/" + id).get("author").asString());

        edit.remove("quantity");
        edit.remove("expectedQuantity");
        admin.put(update, edit, 200);
        assertEquals("Bob", admin.get(PRODUCTS + "/" + id).get("author").asString());
        assertEquals(0, quantity(admin, id));
        admin.put(reservation + "/release", null, 204);
        assertEquals(1, quantity(admin, id));

        edit.put("expectedQuantity", 1);
        edit.put("quantity", 3);
        admin.put(update, edit, 200);
        assertEquals(3, quantity(admin, id));
    }

    @Test
    void rejectedReservationRollsBackEveryItemAndTheReservationRow() {
        var admin = admin();
        String first = createBook(admin, 1);
        String second = createBook(admin, 2);
        UUID order = UUID.randomUUID();
        String path = PRODUCTS + "/reservations/" + order;
        admin.put(path, List.of(reservation(first, 1), reservation(second, 3)), 400);
        assertEquals(1, quantity(admin, first));
        assertEquals(2, quantity(admin, second));
        assertEquals(0, market.database("product_db").queryForObject(
                "SELECT count(*) FROM product_reservations WHERE order_uuid = ?", Integer.class, order));

        admin.put(path, List.of(Map.of("productId", first, "quantity", 1, "unitPrice", PRICE - 1)), 400);
        assertEquals(1, quantity(admin, first));
        admin.put(path, List.of(reservation(first, 1), reservation(second, 2)), 204);
        assertEquals(0, quantity(admin, first));
        assertEquals(0, quantity(admin, second));
    }

    @Test
    void reservationAndReleaseAreIdempotentAndConfirmationIsFinal() {
        var admin = admin();
        String bookId = createBook(admin, 4);
        String path = PRODUCTS + "/reservations/" + UUID.randomUUID();
        var items = List.of(reservation(bookId, 2));
        customer().api().put(path, items, 403);
        admin.put(path, items, 204);
        admin.put(path, items, 204);
        admin.put(path, List.of(reservation(bookId, 1)), 400);
        assertEquals(2, quantity(admin, bookId));

        admin.put(path + "/release", null, 204);
        admin.put(path + "/release", null, 204);
        admin.put(path + "/confirm", null, 400);
        assertEquals(4, quantity(admin, bookId));

        String another = PRODUCTS + "/reservations/" + UUID.randomUUID();
        admin.put(another, items, 204);
        admin.put(another + "/confirm", null, 204);
        admin.put(another + "/release", null, 400);
        assertEquals(2, quantity(admin, bookId));
    }

    @Test
    void twoOrdersCannotReserveTheSameLastCopy() throws Exception {
        var admin = admin();
        String bookId = createBook(admin, 1);
        var start = new CyclicBarrier(2);
        Callable<Integer> reserve = () -> {
            String path = PRODUCTS + "/reservations/" + UUID.randomUUID();
            start.await(5, TimeUnit.SECONDS);
            return admin.send("PUT", path, List.of(reservation(bookId, 1))).statusCode();
        };
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = pool.submit(reserve);
            var second = pool.submit(reserve);
            assertEquals(List.of(204, 400), Stream.of(first.get(), second.get()).sorted().toList());
        }
        assertEquals(0, quantity(admin, bookId));
        assertEquals(1, market.database("product_db").queryForObject(
                "SELECT count(*) FROM reserved_products WHERE product_uuid = ?", Integer.class, UUID.fromString(bookId)));
    }

    private int quantity(Api api, String bookId) {
        return api.get(PRODUCTS + "/" + bookId).get("quantity").asInt();
    }
}
