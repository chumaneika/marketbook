package org.magasbook.auth.kafka.publisher;

import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.auth.dto.kafka.AccountRegisteredEvent;
import org.magasbook.auth.repository.AccountOutboxRepository;
import org.magasbook.messaging.OutboxRelay;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class AccountRegisteredPublisher {
    private final OutboxRelay outboxRelay;
    private final AccountOutboxRepository accountOutboxRepository;
    private final ObjectMapper objectMapper;
    private final NewTopic accountRegisteredTopic;

    public AccountRegisteredPublisher(OutboxRelay outboxRelay, AccountOutboxRepository accountOutboxRepository,
            ObjectMapper objectMapper, @Qualifier("accountRegisteredTopic") NewTopic accountRegisteredTopic) {
        this.outboxRelay = outboxRelay;
        this.accountOutboxRepository = accountOutboxRepository;
        this.objectMapper = objectMapper;
        this.accountRegisteredTopic = accountRegisteredTopic;
    }

    @Scheduled(fixedDelayString = "${app.kafka.account-outbox-poll-delay:1s}")
    public void publishPending() {
        outboxRelay.publishPending(() -> accountOutboxRepository.lockNext().map(row ->
                new OutboxRelay.Message(row.id(), accountRegisteredTopic.name(), row.accountId().toString(),
                        objectMapper.writeValueAsString(new AccountRegisteredEvent(row.accountId())))),
                accountOutboxRepository::delete);
    }
}
