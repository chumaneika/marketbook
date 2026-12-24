package org.magasbook.order.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.magasbook.order.dto.kafka.ProductBackInStockEvent;
import org.magasbook.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ProductBackInStockListener {

    private final ObjectMapper objectMapper;
    private final OrderService orderService;

    @KafkaListener(topics = "#{@productBackInStockTopic.name()}")
    public void onProductBackInStock(String payload) {
        ProductBackInStockEvent event = objectMapper.readValue(payload, ProductBackInStockEvent.class);
        orderService.markProductBackInStock(event.productId());
    }
}
