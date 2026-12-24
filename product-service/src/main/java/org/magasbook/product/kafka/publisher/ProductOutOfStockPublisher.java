package org.magasbook.product.kafka.publisher;

import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.product.dto.kafka.ProductOutOfStockEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class ProductOutOfStockPublisher {
    private static final Logger log = LoggerFactory.getLogger(ProductOutOfStockPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final NewTopic productOutOfStockTopic;

    public ProductOutOfStockPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Qualifier("productOutOfStockTopic") NewTopic productOutOfStockTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.productOutOfStockTopic = productOutOfStockTopic;
    }

    public void publish(ProductOutOfStockEvent event) {
        String messageKey = event.productId().toString();
        try {
            kafkaTemplate.send(productOutOfStockTopic.name(), messageKey, objectMapper.writeValueAsString(event))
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
