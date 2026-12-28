package org.magasbook.messaging;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.MockProducer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.mock.MockProducerFactory;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;

class MessagingTest {
    @EnableTransactionManagement
    static class Transactions {}

    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    private final SingleConnectionDataSource database = new SingleConnectionDataSource("jdbc:h2:mem:;MODE=PostgreSQL", true);
    private final JdbcTemplate jdbc = new JdbcTemplate(database);
    private final DataSourceTransactionManager transactions = new DataSourceTransactionManager(database);
    private EventInbox inbox;

    @BeforeEach
    void init() {
        context.register(Transactions.class, EventInbox.class);
        context.registerBean(JdbcTemplate.class, () -> jdbc);
        context.registerBean(DataSourceTransactionManager.class, () -> transactions);
        context.refresh();
        inbox = context.getBean(EventInbox.class);
        jdbc.execute("CREATE TABLE processed_events (topic TEXT, event_id TEXT, PRIMARY KEY (topic, event_id))");
        jdbc.execute("CREATE TABLE outbox (id BIGINT PRIMARY KEY)");
    }

    @AfterEach
    void close() {
        context.close();
        database.destroy();
    }

    @Test
    void brokerFailureLeavesPendingEvent() {
        jdbc.update("INSERT INTO outbox VALUES (1)");
        var producer = producer();
        producer.sendException = new IllegalStateException("broker unavailable");
        assertThrows(IllegalStateException.class, () -> relay(producer).publishPending(this::pending, this::delete));
        assertTrue(pending().isPresent());
    }

    @Test
    void rollbackAfterAcknowledgementReplaysWithSameIdentity() {
        jdbc.update("INSERT INTO outbox VALUES (1)");
        var first = producer();
        assertThrows(IllegalStateException.class, () -> relay(first).publishPending(this::pending, id -> {
            delete(id);
            throw new IllegalStateException("commit failed");
        }));
        var retry = producer();
        relay(retry).publishPending(this::pending, this::delete);
        assertTrue(pending().isEmpty());

        var original = delivered(first, 10);
        var replay = delivered(retry, 11);
        assertEquals("order-1:1", new String(original.headers().lastHeader("event-id").value(), StandardCharsets.UTF_8));
        inbox.process(original, () -> jdbc.update("INSERT INTO outbox VALUES (2)"));
        inbox.process(replay, () -> fail("duplicate was processed"));
        assertEquals(2, pending().orElseThrow().id());
    }

    @Test
    void failedConsumerRollsBackMarkerAndBusinessChange() {
        var record = new ConsumerRecord<>("topic", 0, 12, "key", "{}");
        assertThrows(IllegalStateException.class, () -> inbox.process(record, () -> {
            jdbc.update("INSERT INTO outbox VALUES (1)");
            throw new IllegalStateException("consumer failed");
        }));
        assertTrue(pending().isEmpty());
        inbox.process(record, () -> jdbc.update("INSERT INTO outbox VALUES (1)"));
        assertTrue(pending().isPresent());
        inbox.process(record, () -> fail("legacy record at same offset was processed twice"));
    }

    private Optional<OutboxRelay.Message> pending() {
        return jdbc.query("SELECT id FROM outbox ORDER BY id LIMIT 1 FOR UPDATE",
                (row, index) -> new OutboxRelay.Message(row.getLong(1), "topic", "order-1", "{}"))
                .stream().findFirst();
    }

    private void delete(long id) {
        jdbc.update("DELETE FROM outbox WHERE id = ?", id);
    }

    private MockProducer<String, String> producer() {
        return new MockProducer<>(true, null, new StringSerializer(), new StringSerializer());
    }

    private OutboxRelay relay(MockProducer<String, String> producer) {
        return new OutboxRelay(new TransactionTemplate(transactions),
                new KafkaTemplate<>(new MockProducerFactory<>(() -> producer)));
    }

    private ConsumerRecord<String, String> delivered(MockProducer<String, String> producer, long offset) {
        var sent = producer.history().getFirst();
        var record = new ConsumerRecord<>(sent.topic(), 0, offset, sent.key(), sent.value());
        sent.headers().forEach(record.headers()::add);
        return record;
    }
}
