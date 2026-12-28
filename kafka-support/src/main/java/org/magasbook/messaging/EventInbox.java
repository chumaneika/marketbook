package org.magasbook.messaging;

import java.nio.charset.StandardCharsets;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

public class EventInbox {
    private final JdbcTemplate jdbcTemplate;

    public EventInbox(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void process(ConsumerRecord<String, String> record, Runnable handler) {
        var header = record.headers().lastHeader("event-id");
        // Records produced before the outbox rollout have no event ID.
        String eventId = header == null || header.value() == null || header.value().length == 0
                ? "offset:" + record.partition() + ":" + record.offset()
                : new String(header.value(), StandardCharsets.UTF_8);
        int inserted = jdbcTemplate.update("""
                INSERT INTO processed_events (topic, event_id) VALUES (?, ?)
                ON CONFLICT DO NOTHING
                """, record.topic(), eventId);
        if (inserted == 1) {
            handler.run();
        }
    }
}
