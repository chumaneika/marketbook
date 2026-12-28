package org.magasbook.review.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.magasbook.messaging.EventInbox;
import org.magasbook.review.dto.kafka.OrderCompletedEvent;
import org.magasbook.review.service.PurchaseService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class OrderCompletedListener {
    private final EventInbox eventInbox;
    private final ObjectMapper objectMapper;
    private final PurchaseService purchaseService;

    @KafkaListener(topics = "#{@orderCompletedTopic.name()}")
    public void onOrderCompleted(ConsumerRecord<String, String> record) {
        eventInbox.process(record, () -> {
            purchaseService.recordOrder(objectMapper.readValue(record.value(), OrderCompletedEvent.class));
        });
    }
}
