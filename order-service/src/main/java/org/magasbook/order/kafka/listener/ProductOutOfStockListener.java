package org.magasbook.order.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.magasbook.order.dto.kafka.ProductOutOfStockEvent;
import org.magasbook.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ProductOutOfStockListener {
    private final ObjectMapper objectMapper;
    private final OrderService orderService;

    @KafkaListener(topics = "#{@productOutOfStockTopic.name()}")
    public void onProductOutOfStock(String payload) {
        ProductOutOfStockEvent event = objectMapper.readValue(payload, ProductOutOfStockEvent.class);
        orderService.markProductOutOfStock(event.productId());
    }
}
