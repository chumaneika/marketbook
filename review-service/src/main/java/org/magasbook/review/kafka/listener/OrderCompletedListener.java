package org.magasbook.review.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.magasbook.review.dto.kafka.OrderCompletedEvent;
import org.magasbook.review.service.PurchaseService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class OrderCompletedListener {
    private final ObjectMapper objectMapper;
    private final PurchaseService purchaseService;

    @KafkaListener(topics = "#{@orderCompletedTopic.name()}")
    public void onOrderCompleted(String payload) {
        purchaseService.recordOrder(objectMapper.readValue(payload, OrderCompletedEvent.class));
    }
}
