package org.magasbook.notification.kafka.listener;

import java.time.Instant;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.magasbook.messaging.EventInbox;
import org.magasbook.notification.dto.kafka.ProductBackInStockEvent;
import org.magasbook.notification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ProductBackInStockListener {
    private final EventInbox eventInbox;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @KafkaListener(topics = "#{@productBackInStockTopic.name()}")
    public void onProductBackInStock(ConsumerRecord<String, String> record) {
        eventInbox.process(record, () -> {
            var event = objectMapper.readValue(record.value(), ProductBackInStockEvent.class);
            notificationService.productBackInStock(event.productId(), Instant.ofEpochMilli(record.timestamp()));
        });
    }
}
