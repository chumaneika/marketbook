package org.magasbook.user.kafka.publisher;

import java.util.UUID;

import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.user.dto.kafka.UserContactsUpdatedEvent;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
@EnableScheduling
public class UserContactsUpdatedPublisher {
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper objectMapper;
    private final NewTopic topic;

    public UserContactsUpdatedPublisher(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka,
            ObjectMapper objectMapper, @Qualifier("userContactsUpdatedTopic") NewTopic topic) {
        this.jdbc = jdbc;
        this.kafka = kafka;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @Scheduled(fixedDelayString = "${app.kafka.contacts-poll-delay:1s}")
    @Transactional
    public void publishPending() {
        var events = jdbc.query("""
                SELECT user_uuid, version, email, telegram_chat_id FROM contact_outbox
                ORDER BY version LIMIT 50 FOR UPDATE
                """, (row, index) -> UserContactsUpdatedEvent.from(row.getObject("user_uuid", UUID.class),
                row.getLong("version"), row.getString("email"), row.getObject("telegram_chat_id", Long.class)));
        for (var event : events) {
            kafka.send(topic.name(), event.userUuid().toString(), objectMapper.writeValueAsString(event)).join();
            jdbc.update("DELETE FROM contact_outbox WHERE version = ?", event.version());
        }
    }
}
