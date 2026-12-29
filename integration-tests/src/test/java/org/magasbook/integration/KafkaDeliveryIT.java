package org.magasbook.integration;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KafkaDeliveryIT extends MarketITSupport {
    @Test
    void failureToWriteOutboxRollsBackCheckout() {
        var buyer = customer().api();
        var book = createBook(admin(), 3);
        var cart = buyer.post(ORDERS + "/cart/items", Map.of("productId", book, "quantity", 1), 200);
        UUID id = UUID.fromString(cart.get("id").asString());
        String checkout = ORDERS + "/" + id + "/checkout";
        var database = market.database("order_db");

        // Fail just this order's outbox insert, leaving the publisher and other orders running.
        database.execute("ALTER TABLE outbox_events ADD CONSTRAINT reject_test_order CHECK (order_uuid <> '" + id + "')");
        try {
            buyer.put(checkout, null, 500);
            assertEquals(cart, buyer.get(ORDERS + "/cart"));
            assertTrue(buyer.get(ORDERS).get("content").isEmpty());
        } finally {
            database.execute("ALTER TABLE outbox_events DROP CONSTRAINT reject_test_order");
        }
        assertEquals("PENDING", buyer.put(checkout, null, 200).get("status").asString());
    }

    @Test
    void replayOfPublishedCompletionIsDeduplicatedInBothConsumerDatabases() throws Exception {
        var buyer = customer();
        var admin = admin();
        String book = createBook(admin, 4);
        String order = checkout(buyer.api(), book);
        fulfill(admin, order, book);
        var review = market.database("review_db");
        var notifications = market.database("notification_db");
        String eventIds = "SELECT event_id FROM processed_events WHERE topic = 'order.completed' AND event_id LIKE ?";
        String prefix = order + ":%";
        eventually("same published event reached both inboxes").untilAsserted(() -> {
            assertEquals(1, review.queryForList(eventIds, prefix).size());
            assertEquals(1, notifications.queryForList(eventIds, prefix).size());
            assertEquals(0, market.database("order_db").queryForObject(
                    "SELECT count(*) FROM outbox_events WHERE order_uuid = ?", Integer.class, UUID.fromString(order)));
        });
        String eventId = review.queryForObject(eventIds, String.class, prefix);
        assertEquals(eventId, notifications.queryForObject(eventIds, String.class, prefix));

        // A later record on the same partition tells us both listeners have passed the replay.
        String nextOrder = UUID.randomUUID().toString();
        try (var producer = new KafkaProducer<>(Map.of("bootstrap.servers", market.bootstrapServers()),
                new StringSerializer(), new StringSerializer())) {
            sendCompletion(producer, order, buyer.id(), book, eventId);
            sendCompletion(producer, nextOrder, buyer.id(), book, nextOrder + ":1");
        }
        eventually("listeners reached next order").untilAsserted(() -> {
            assertEquals(1, review.queryForList(eventIds, nextOrder + ":%").size());
            assertEquals(1, notifications.queryForList(eventIds, nextOrder + ":%").size());
        });
        assertEquals(1, review.queryForObject("SELECT count(*) FROM completed_order_products WHERE order_uuid = ?",
                Integer.class, UUID.fromString(order)));
        assertEquals(1, notifications.queryForObject(
                "SELECT count(*) FROM notifications WHERE source_uuid = ? AND type = 'ORDER_COMPLETED'",
                Integer.class, UUID.fromString(order)));
    }

    private void sendCompletion(KafkaProducer<String, String> producer, String order, UUID buyer, String book,
            String eventId) throws Exception {
        String payload = Api.JSON.writeValueAsString(Map.of("orderId", order, "userId", buyer, "productIds", List.of(book)));
        var record = new ProducerRecord<>("order.completed", 0, order, payload);
        record.headers().add("event-id", eventId.getBytes(StandardCharsets.UTF_8));
        producer.send(record).get(15, TimeUnit.SECONDS);
    }
}
