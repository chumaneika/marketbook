package org.magasbook.integration;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import org.awaitility.core.ConditionFactory;
import org.junit.jupiter.api.extension.RegisterExtension;
import tools.jackson.databind.JsonNode;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

abstract class MarketITSupport {
    static final String USERS = "/api/v1/users";
    static final String PRODUCTS = "/api/v1/products";
    static final String ORDERS = "/api/v1/orders";
    static final String REVIEWS = "/api/v1/review";
    static final String NOTIFICATIONS = "/api/v1/notifications";
    static final String PASSWORD = "test-password";
    static final int PRICE = 750;
    private static final AtomicLong PHONES = new AtomicLong(79990000000L);

    @RegisterExtension
    static final MarketStack market = new MarketStack();

    final Api guest = new Api(market.url("api-gateway"), null);

    record Account(UUID id, String phone, String refreshToken, Api api) {}

    Account customer() {
        return register("AUTHENTICATED");
    }

    Api admin() {
        return register("ADMIN").api();
    }

    Account register(String role) {
        String phone = "+" + PHONES.incrementAndGet();
        var credentials = Map.of("numberPhone", phone, "password", PASSWORD);
        guest.post("/auth/register", credentials, 201);
        var auth = market.database("auth_db");
        // The application has no public endpoint to bootstrap the first administrator.
        if (!role.equals("AUTHENTICATED")) {
            assertEquals(1, auth.update("UPDATE auth_accounts SET role = ? WHERE phone_number = ?", role, phone));
        }
        UUID id = auth.queryForObject("SELECT id FROM auth_accounts WHERE phone_number = ?", UUID.class, phone);
        var tokens = guest.post("/auth/login", credentials, 200);
        return new Account(id, phone, tokens.get("refreshToken").asString(), authenticated(tokens));
    }

    Api authenticated(JsonNode tokens) {
        return new Api(market.url("api-gateway"), tokens.get("token").asString());
    }

    String createBook(Api admin, int quantity) {
        String suffix = UUID.randomUUID().toString().substring(0, 12);
        var category = admin.post(PRODUCTS + "/categories", Map.of("title", "Category " + suffix), 201);
        var book = admin.post(PRODUCTS + "/create", Map.of(
                "title", "Book " + suffix, "description", "A test book with a full description",
                "price", PRICE, "categoryId", category.get("id").asString(), "photo", "cover.jpg",
                "author", "Alice", "quantity", quantity, "weight", 0.4), 200);
        return book.get("id").asString();
    }

    Map<String, Object> reservation(String bookId, int quantity) {
        return Map.of("productId", bookId, "unitPrice", PRICE, "quantity", quantity);
    }

    String checkout(Api buyer, String bookId) {
        var cart = buyer.post(ORDERS + "/cart/items", Map.of("productId", bookId, "quantity", 1), 200);
        String orderId = cart.get("id").asString();
        buyer.put(ORDERS + "/" + orderId + "/checkout", null, 200);
        return orderId;
    }

    void fulfill(Api admin, String orderId, String bookId) {
        String reserve = PRODUCTS + "/reservations/" + orderId;
        admin.put(reserve, List.of(reservation(bookId, 1)), 204);
        for (String action : List.of("confirm", "start-processing", "ready-for-pickup", "complete")) {
            admin.put(ORDERS + "/admin/" + orderId + "/" + action, null, 204);
        }
        admin.put(reserve + "/confirm", null, 204);
    }

    ConditionFactory eventually(String description) {
        return await().alias(description).atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(200));
    }

    String receivedEmail(String recipient, String subject) {
        var inbox = new Api(market.mailUrl(), null);
        String id = eventually("mail to " + recipient + " / " + subject).until(
                () -> inbox.get("/api/v1/messages").get("messages").valueStream()
                        .filter(message -> subject.equals(message.get("Subject").asString()))
                        .filter(message -> recipient.equals(message.get("To").get(0).get("Address").asString()))
                        .map(message -> message.get("ID").asString())
                        .findFirst().orElse(null),
                java.util.Objects::nonNull);
        return inbox.get("/api/v1/message/" + id).get("Text").asString().strip();
    }
}
