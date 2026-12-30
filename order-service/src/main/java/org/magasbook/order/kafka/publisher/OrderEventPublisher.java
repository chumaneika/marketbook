package org.magasbook.order.kafka.publisher;

import java.util.Map;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.messaging.OutboxRelay;
import org.magasbook.order.repository.OutboxEventRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderEventPublisher {
    private final OutboxRelay outboxRelay;
    private final OutboxEventRepository outboxEventRepository;
    // Bean names are the stable event types stored in outbox_events.
    private final Map<String, NewTopic> topics;

    @Scheduled(scheduler = "kafkaScheduler", fixedDelayString = "${app.kafka.order-outbox-poll-delay:1s}")
    public void publishPending() {
        outboxRelay.publishPending(() -> outboxEventRepository.lockNext().map(row ->
                new OutboxRelay.Message(row.id(), topics.get(row.eventType()).name(),
                        row.orderUuid().toString(), row.payload())),
                outboxEventRepository::delete);
    }
}
