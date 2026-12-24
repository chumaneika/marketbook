package org.magasbook.auth.kafka.publisher;

import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.auth.dto.kafka.AccountRegisteredEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Component
public class AccountRegisteredPublisher {
    private static final Logger log = LoggerFactory.getLogger(AccountRegisteredPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final NewTopic accountRegisteredTopic;

    public AccountRegisteredPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
            @Qualifier("accountRegisteredTopic") NewTopic accountRegisteredTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.accountRegisteredTopic = accountRegisteredTopic;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(AccountRegisteredEvent event) {
        String messageKey = event.accountId().toString();
        try {
            kafkaTemplate.send(accountRegisteredTopic.name(), messageKey, objectMapper.writeValueAsString(event))
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.error("Failed to publish registration for account {}", messageKey, error);
                        }
                    });
        } catch (RuntimeException error) {
            log.error("Failed to publish registration for account {}", messageKey, error);
        }
    }
}
