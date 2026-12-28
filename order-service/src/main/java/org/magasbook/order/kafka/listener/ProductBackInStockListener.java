package org.magasbook.order.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.magasbook.messaging.EventInbox;
import org.magasbook.order.dto.kafka.ProductBackInStockEvent;
import org.magasbook.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ProductBackInStockListener {

    private final EventInbox eventInbox;
    private final ObjectMapper objectMapper;
    private final OrderService orderService;

    @KafkaListener(topics = "#{@productBackInStockTopic.name()}")
    public void onProductBackInStock(ConsumerRecord<String, String> record) {
        eventInbox.process(record, () -> {
            ProductBackInStockEvent event = objectMapper.readValue(record.value(), ProductBackInStockEvent.class);
            orderService.markProductBackInStock(event.productId(), event.version());
        });
    }
}
