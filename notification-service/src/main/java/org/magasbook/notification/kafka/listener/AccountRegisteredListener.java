package org.magasbook.notification.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.magasbook.notification.dto.kafka.AccountRegisteredEvent;
import org.magasbook.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class AccountRegisteredListener {
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(topics = "#{@accountRegisteredTopic.name()}")
    public void onAccountRegistered(String payload) {
        var event = objectMapper.readValue(payload, AccountRegisteredEvent.class);
        notificationService.accountRegistered(event.accountId());
    }
}
