package org.magasbook.messaging;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.function.LongConsumer;
import java.util.function.Supplier;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;

public class OutboxRelay {
    private static final int MAX_EVENTS_PER_POLL = 50;

    private final TransactionTemplate transactionTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxRelay(TransactionTemplate transactionTemplate, KafkaTemplate<String, String> kafkaTemplate) {
        this.transactionTemplate = transactionTemplate;
        this.kafkaTemplate = kafkaTemplate;
    }

    public record Message(long id, String topic, String key, String payload) {}

    public void publishPending(Supplier<Optional<Message>> lockNext, LongConsumer delete) {
        for (int i = 0; i < MAX_EVENTS_PER_POLL; i++) {
            // Commit each acknowledgement separately. A crash after send can replay the same row.
            boolean sent = Boolean.TRUE.equals(transactionTemplate.execute(status -> {
                var pending = lockNext.get();
                if (pending.isEmpty()) {
                    return false;
                }
                Message message = pending.get();
                var record = new ProducerRecord<>(message.topic(), message.key(), message.payload());
                String eventId = message.key() + ":" + message.id();
                record.headers().add("event-id", eventId.getBytes(StandardCharsets.UTF_8));
                kafkaTemplate.send(record).join();
                delete.accept(message.id());
                return true;
            }));
            if (!sent) {
                return;
            }
        }
    }
}
