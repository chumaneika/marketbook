package org.magasbook.notification.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.magasbook.notification.dto.kafka.UserContactsUpdatedEvent;
import org.magasbook.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class UserContactsUpdatedListener {
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(topics = "#{@userContactsUpdatedTopic.name()}")
    public void onContactsUpdated(String payload) {
        notificationService.updateContacts(objectMapper.readValue(payload, UserContactsUpdatedEvent.class));
    }
}
