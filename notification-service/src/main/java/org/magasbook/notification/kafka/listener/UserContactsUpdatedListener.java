package org.magasbook.notification.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.magasbook.messaging.EventInbox;
import org.magasbook.notification.dto.kafka.UserContactsUpdatedEvent;
import org.magasbook.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class UserContactsUpdatedListener {
    private final EventInbox eventInbox;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(topics = "#{@userContactsUpdatedTopic.name()}")
    public void onContactsUpdated(ConsumerRecord<String, String> record) {
        eventInbox.process(record, () -> {
            notificationService.updateContacts(objectMapper.readValue(record.value(), UserContactsUpdatedEvent.class));
        });
    }
}
