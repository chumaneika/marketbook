package org.magasbook.product.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.magasbook.messaging.EventInbox;
import org.magasbook.product.dto.kafka.OrderStatusEvent;
import org.magasbook.product.service.ProductReservationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class OrderCancelledListener {
    private final EventInbox eventInbox;
    private final ObjectMapper objectMapper;
    private final ProductReservationService reservationService;

    @KafkaListener(topics = "#{@orderCancelledTopic.name()}")
    public void onOrderCancelled(ConsumerRecord<String, String> record) {
        eventInbox.process(record, () -> {
            var event = objectMapper.readValue(record.value(), OrderStatusEvent.class);
            reservationService.releaseCancelledOrder(event.orderId());
        });
    }
}
