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
    private static final String ORDER_COMPLETED = "order.completed";

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(OrderCompletedEvent event) {
        jdbcTemplate.update("""
                INSERT INTO outbox_events (order_uuid, event_type, payload)
                VALUES (?, ?, CAST(? AS jsonb))
                """, event.orderId(), ORDER_COMPLETED, objectMapper.writeValueAsString(event));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<PendingEvent> lockNextOrderCompleted() {
        return jdbcTemplate.query("""
                SELECT id, order_uuid, payload FROM outbox_events
                WHERE event_type = ?
                ORDER BY id LIMIT 1 FOR UPDATE SKIP LOCKED
                """, (row, index) -> new PendingEvent(row.getLong("id"),
                row.getObject("order_uuid", UUID.class), row.getString("payload")), ORDER_COMPLETED)
                .stream().findFirst();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void delete(long id) {
        jdbcTemplate.update("DELETE FROM outbox_events WHERE id = ?", id);
    }

    public record PendingEvent(long id, UUID orderUuid, String payload) { }
}