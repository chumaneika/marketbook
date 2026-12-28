package org.magasbook.product.kafka.publisher;

import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.messaging.OutboxRelay;
import org.magasbook.product.dto.kafka.ProductBackInStockEvent;
import org.magasbook.product.dto.kafka.ProductOutOfStockEvent;
import org.magasbook.product.repository.StockOutboxRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class StockOutboxPublisher {
    private final OutboxRelay outboxRelay;
    private final StockOutboxRepository stockOutboxRepository;
    private final ObjectMapper objectMapper;
    private final NewTopic productOutOfStockTopic;
    private final NewTopic productBackInStockTopic;

    public StockOutboxPublisher(OutboxRelay outboxRelay, StockOutboxRepository stockOutboxRepository,
            ObjectMapper objectMapper,
            @Qualifier("productOutOfStockTopic") NewTopic productOutOfStockTopic,
            @Qualifier("productBackInStockTopic") NewTopic productBackInStockTopic) {
        this.outboxRelay = outboxRelay;
        this.stockOutboxRepository = stockOutboxRepository;
        this.objectMapper = objectMapper;
        this.productOutOfStockTopic = productOutOfStockTopic;
        this.productBackInStockTopic = productBackInStockTopic;
    }

    @Scheduled(fixedDelayString = "${app.kafka.stock-outbox-poll-delay:1s}")
    public void publishPending() {
        outboxRelay.publishPending(() -> stockOutboxRepository.lockNext().map(this::toMessage),
                stockOutboxRepository::delete);
    }

    private OutboxRelay.Message toMessage(StockOutboxRepository.StockChange change) {
        boolean soldOut = change.quantity() == 0;
        String topic = soldOut ? productOutOfStockTopic.name() : productBackInStockTopic.name();
        Object event = soldOut ? new ProductOutOfStockEvent(change.productId(), change.version())
                : new ProductBackInStockEvent(change.productId(), change.quantity(), change.version());
        return new OutboxRelay.Message(change.version(), topic, change.productId().toString(),
                objectMapper.writeValueAsString(event));
    }
}
