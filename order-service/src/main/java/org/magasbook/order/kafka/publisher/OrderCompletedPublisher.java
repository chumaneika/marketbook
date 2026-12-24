package org.magasbook.order.kafka.publisher;

import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.order.dto.kafka.OrderCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Component
public class OrderCompletedPublisher {
    private static final Logger log = LoggerFactory.getLogger(OrderCompletedPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final NewTopic orderCompletedTopic;

    public OrderCompletedPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
            @Qualifier("orderCompletedTopic") NewTopic orderCompletedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.orderCompletedTopic = orderCompletedTopic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OrderCompletedEvent event) {
        String messageKey = event.orderId().toString();
        try {
            kafkaTemplate.send(orderCompletedTopic.name(), messageKey, objectMapper.writeValueAsString(event))
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("Failed to publish completion for order {}", messageKey, error);
                        }
                    });
        } catch (RuntimeException error) {
            log.error("Failed to publish completion for order {}", messageKey, error);
        }
    }
}
