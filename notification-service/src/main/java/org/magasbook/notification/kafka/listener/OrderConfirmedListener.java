package org.magasbook.notification.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.magasbook.messaging.EventInbox;
import org.magasbook.notification.dto.kafka.OrderStatusEvent;
import org.magasbook.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class OrderConfirmedListener {
    private final EventInbox eventInbox;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(topics = "#{@orderConfirmedTopic.name()}")
    public void onOrderConfirmed(ConsumerRecord<String, String> record) {
        eventInbox.process(record, () -> {
            var event = objectMapper.readValue(record.value(), OrderStatusEvent.class);
            notificationService.orderConfirmed(event.userId(), event.orderId());
        });
    }
}
