package org.magasbook.notification.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.magasbook.notification.dto.kafka.OrderCompletedEvent;
import org.magasbook.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class OrderCompletedListener {
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(topics = "#{@orderCompletedTopic.name()}")
    public void onOrderCompleted(String payload) {
        var event = objectMapper.readValue(payload, OrderCompletedEvent.class);
        notificationService.orderCompleted(event.userId(), event.orderId());
    }
}
