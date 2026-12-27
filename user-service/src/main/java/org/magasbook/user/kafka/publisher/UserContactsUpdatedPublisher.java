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
    private final JdbcTemplate jdbcTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final NewTopic userContactsUpdatedTopic;

    public UserContactsUpdatedPublisher(JdbcTemplate jdbcTemplate, KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper, @Qualifier("userContactsUpdatedTopic") NewTopic userContactsUpdatedTopic) {
        this.jdbcTemplate = jdbcTemplate;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.userContactsUpdatedTopic = userContactsUpdatedTopic;
    }

    @Scheduled(fixedDelayString = "${app.kafka.contacts-poll-delay:1s}")
    @Transactional
    public void publishPending() {
        var events = jdbcTemplate.query("""
                SELECT user_uuid, version, email, telegram_chat_id FROM contact_outbox
                ORDER BY version LIMIT 50 FOR UPDATE
                """, (row, index) -> UserContactsUpdatedEvent.from(row.getObject("user_uuid", UUID.class),
                row.getLong("version"), row.getString("email"), row.getObject("telegram_chat_id", Long.class)));
        for (var event : events) {
            kafkaTemplate.send(userContactsUpdatedTopic.name(), event.userUuid().toString(),
                    objectMapper.writeValueAsString(event)).join();
            jdbcTemplate.update("DELETE FROM contact_outbox WHERE version = ?", event.version());
        }
    }
}
