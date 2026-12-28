package org.magasbook.user.kafka.publisher;

import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.messaging.OutboxRelay;
import org.magasbook.user.dto.kafka.UserContactsUpdatedEvent;
import org.magasbook.user.repository.ContactOutboxRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@EnableScheduling
public class UserContactsUpdatedPublisher {
    private final OutboxRelay outboxRelay;
    private final ContactOutboxRepository contactOutboxRepository;
    private final ObjectMapper objectMapper;
    private final NewTopic userContactsUpdatedTopic;

    public UserContactsUpdatedPublisher(OutboxRelay outboxRelay, ContactOutboxRepository contactOutboxRepository,
            ObjectMapper objectMapper, @Qualifier("userContactsUpdatedTopic") NewTopic userContactsUpdatedTopic) {
        this.outboxRelay = outboxRelay;
        this.contactOutboxRepository = contactOutboxRepository;
        this.objectMapper = objectMapper;
        this.userContactsUpdatedTopic = userContactsUpdatedTopic;
    }

    @Scheduled(fixedDelayString = "${app.kafka.contacts-poll-delay:1s}")
    public void publishPending() {
        outboxRelay.publishPending(() -> contactOutboxRepository.lockNext().map(this::toMessage),
                contactOutboxRepository::delete);
    }

    private OutboxRelay.Message toMessage(ContactOutboxRepository.ContactSnapshot snapshot) {
        var event = UserContactsUpdatedEvent.from(snapshot.userUuid(), snapshot.version(),
                snapshot.email(), snapshot.telegramChatId());
        return new OutboxRelay.Message(event.version(), userContactsUpdatedTopic.name(),
                event.userUuid().toString(), objectMapper.writeValueAsString(event));
    }
}
