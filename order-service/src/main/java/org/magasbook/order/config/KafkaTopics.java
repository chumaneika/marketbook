package org.magasbook.order.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopics {
    @Bean
    NewTopic productOutOfStockTopic(@Value("${app.kafka.topics.product-out-of-stock}") String topicName) {
        return TopicBuilder.name(topicName)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean("order.completed")
    NewTopic orderCompletedTopic(@Value("${app.kafka.topics.order-completed}") String topicName) {
        return TopicBuilder.name(topicName)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean("order.created")
    NewTopic orderCreatedTopic(@Value("${app.kafka.topics.order-created}") String topicName) {
        return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
    }

    @Bean("order.confirmed")
    NewTopic orderConfirmedTopic(@Value("${app.kafka.topics.order-confirmed}") String topicName) {
        return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
    }

    @Bean("order.ready-for-pickup")
    NewTopic orderReadyForPickupTopic(@Value("${app.kafka.topics.order-ready-for-pickup}") String topicName) {
        return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
    }

    @Bean("order.cancelled")
    NewTopic orderCancelledTopic(@Value("${app.kafka.topics.order-cancelled}") String topicName) {
        return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic productBackInStockTopic(@Value("${app.kafka.topics.product-back-in-stock}") String topicName) {
        return TopicBuilder.name(topicName)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
