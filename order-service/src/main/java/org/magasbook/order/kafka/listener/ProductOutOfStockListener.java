package org.magasbook.order.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.magasbook.messaging.EventInbox;
import org.magasbook.order.dto.kafka.ProductOutOfStockEvent;
import org.magasbook.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ProductOutOfStockListener {
    private final EventInbox eventInbox;
    private final ObjectMapper objectMapper;
    private final OrderService orderService;

    @KafkaListener(topics = "#{@productOutOfStockTopic.name()}")
    public void onProductOutOfStock(ConsumerRecord<String, String> record) {
        eventInbox.process(record, () -> {
            ProductOutOfStockEvent event = objectMapper.readValue(record.value(), ProductOutOfStockEvent.class);
            orderService.markProductOutOfStock(event.productId(), event.version());
        });
    }
}
