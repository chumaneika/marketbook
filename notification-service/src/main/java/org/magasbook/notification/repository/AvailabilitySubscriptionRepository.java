package org.magasbook.notification.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AvailabilitySubscriptionRepository {
    private final JdbcTemplate jdbcTemplate;

    public void subscribe(UUID userId, UUID productId) {
        jdbcTemplate.update("""
                INSERT INTO availability_subscriptions (uuid, user_uuid, product_uuid)
                VALUES (?, ?, ?) ON CONFLICT (user_uuid, product_uuid) DO NOTHING
                """, UUID.randomUUID(), userId, productId);
    }

    public void unsubscribe(UUID userId, UUID productId) {
        jdbcTemplate.update("DELETE FROM availability_subscriptions WHERE user_uuid = ? AND product_uuid = ?",
                userId, productId);
    }

    public List<UUID> findProductIds(UUID userId) {
        return jdbcTemplate.queryForList("""
                SELECT product_uuid FROM availability_subscriptions
                WHERE user_uuid = ? ORDER BY subscribed_at DESC, uuid
                """, UUID.class, userId);
    }

    public List<Subscription> takeSubscriptions(UUID productId, Instant publishedAt) {
        // A replay of an old Kafka record must not consume later subscriptions.
        return jdbcTemplate.query("""
                DELETE FROM availability_subscriptions WHERE product_uuid = ? AND subscribed_at < ?
                RETURNING uuid, user_uuid
                """, (row, index) -> new Subscription(row.getObject("uuid", UUID.class),
                row.getObject("user_uuid", UUID.class)), productId, Timestamp.from(publishedAt.plusMillis(1)));
    }

    public record Subscription(UUID id, UUID userId) {}
}
