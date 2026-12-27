package org.magasbook.notification.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration(proxyBeanMethods = false)
public class KafkaTopics {
    @Bean
    NewTopic userContactsUpdatedTopic(@Value("${app.kafka.topics.user-contacts-updated}") String topicName) {
        return TopicBuilder.name(topicName).partitions(1).replicas(1).compact().build();
    }

    @Bean
    NewTopic accountRegisteredTopic(@Value("${app.kafka.topics.account-registered}") String topicName) {
        return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic orderCompletedTopic(@Value("${app.kafka.topics.order-completed}") String topicName) {
        return TopicBuilder.name(topicName).partitions(1).replicas(1).build();
    }
}
