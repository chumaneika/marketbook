package org.magasbook.order.repository;

import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.order.dto.kafka.OrderCompletedEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Repository
@RequiredArgsConstructor
public class OutboxEventRepository {
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(OrderCompletedEvent event) {
        enqueue(event.orderId(), "order.completed", event);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(UUID orderId, String eventType, Object event) {
        jdbcTemplate.update("""
                INSERT INTO outbox_events (order_uuid, event_type, payload)
                VALUES (?, ?, CAST(? AS jsonb))
                """, orderId, eventType, objectMapper.writeValueAsString(event));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<PendingEvent> lockNext() {
        return jdbcTemplate.query("""
                SELECT id, order_uuid, event_type, payload FROM outbox_events
                ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED
                """, (row, index) -> new PendingEvent(row.getLong("id"),
                row.getObject("order_uuid", UUID.class), row.getString("event_type"), row.getString("payload")))
                .stream().findFirst();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void delete(long id) {
        jdbcTemplate.update("DELETE FROM outbox_events WHERE id = ?", id);
    }

    public record PendingEvent(long id, UUID orderUuid, String eventType, String payload) { }
}
