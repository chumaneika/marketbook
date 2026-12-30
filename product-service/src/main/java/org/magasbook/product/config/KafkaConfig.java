package org.magasbook.product.config;

import java.util.HashMap;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.magasbook.messaging.EventInbox;
import org.magasbook.messaging.InboxErrorHandler;
import org.magasbook.messaging.OutboxRelay;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

@EnableKafka
@Import({OutboxRelay.class, EventInbox.class})
@Configuration(proxyBeanMethods = false)
public class KafkaConfig {
    @Bean
    KafkaAdmin kafkaAdmin(KafkaProperties kafkaProperties) {
        var settings = kafkaProperties.getAdmin();
        var kafkaAdmin = new KafkaAdmin(kafkaProperties.buildAdminProperties());
        kafkaAdmin.setAutoCreate(settings.isAutoCreate());
        kafkaAdmin.setFatalIfBrokerNotAvailable(settings.isFailFast());
        kafkaAdmin.setOperationTimeout(Math.toIntExact(settings.getOperationTimeout().toSeconds()));
        return kafkaAdmin;
    }

    @Bean
    ProducerFactory<String, String> kafkaProducerFactory(KafkaProperties kafkaProperties) {
        var config = new HashMap<>(kafkaProperties.buildProducerProperties());
        config.putIfAbsent(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.putIfAbsent(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        return new DefaultKafkaProducerFactory<>(config);
    }

    @Bean
    ConsumerFactory<String, String> kafkaConsumerFactory(KafkaProperties kafkaProperties) {
        var config = new HashMap<>(kafkaProperties.buildConsumerProperties());
        config.putIfAbsent(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.putIfAbsent(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.putIfAbsent(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        return new DefaultKafkaConsumerFactory<>(config);
    }

    @Bean
    KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory, KafkaProperties kafkaProperties) {
        var listenerContainerFactory = new ConcurrentKafkaListenerContainerFactory<String, String>();
        listenerContainerFactory.setConsumerFactory(consumerFactory);
        listenerContainerFactory.setCommonErrorHandler(new InboxErrorHandler());
        listenerContainerFactory.setAutoStartup(kafkaProperties.getListener().isAutoStartup());
        return listenerContainerFactory;
    }
}
