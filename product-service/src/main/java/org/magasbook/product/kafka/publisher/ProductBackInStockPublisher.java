package org.magasbook.product.kafka.publisher;

import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.product.dto.kafka.ProductBackInStockEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Component
public class ProductBackInStockPublisher {
    private static final Logger log = LoggerFactory.getLogger(ProductOutOfStockPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final NewTopic productBackInStockTopic;

    public ProductBackInStockPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Qualifier("productBackInStockTopic") NewTopic productBackInStockTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.productBackInStockTopic = productBackInStockTopic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(ProductBackInStockEvent event) {
        String messageKey = event.productId().toString();
        try {
            kafkaTemplate.send(productBackInStockTopic.name(), messageKey, objectMapper.writeValueAsString(event))
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("Failed to publish stock status for product {}", messageKey, error);
                        }
                    });
        } catch (RuntimeException error) {
            log.error("Failed to publish stock status for product {}", messageKey, error);
        }
    }
}
