package org.magasbook.order.kafka.publisher;

import org.apache.kafka.clients.admin.NewTopic;
import org.magasbook.messaging.OutboxRelay;
import org.magasbook.order.repository.OutboxEventRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderCompletedPublisher {

    private final OutboxRelay outboxRelay;
    private final OutboxEventRepository outboxEventRepository;
    private final NewTopic orderCompletedTopic;

    public OrderCompletedPublisher(OutboxRelay outboxRelay, OutboxEventRepository outboxEventRepository,
            @Qualifier("orderCompletedTopic") NewTopic orderCompletedTopic) {
        this.outboxRelay = outboxRelay;
        this.outboxEventRepository = outboxEventRepository;
        this.orderCompletedTopic = orderCompletedTopic;
    }

    @Scheduled(fixedDelayString = "${app.kafka.order-outbox-poll-delay:1s}")
    public void publishPending() {
        outboxRelay.publishPending(() -> outboxEventRepository.lockNextOrderCompleted().map(row ->
                new OutboxRelay.Message(row.id(), orderCompletedTopic.name(), row.orderUuid().toString(), row.payload())),
                outboxEventRepository::delete);
    }

}
