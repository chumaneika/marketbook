package org.magasbook.notification.scheduler;

import java.time.LocalDateTime;
import java.util.List;

import lombok.extern.slf4j.Slf4j;
import org.magasbook.notification.exception.NotificationDeliveryException;
import org.magasbook.notification.factory.NotificationFactory;
import org.magasbook.notification.model.NotificationDeliveryEntity;
import org.magasbook.notification.model.NotificationStatus;
import org.magasbook.notification.service.NotificationService;
import org.magasbook.notification.service.persistence.NotificationPersistenceService;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Component
@EnableScheduling
public class NotificationDeliveryWorker {
    private static final int MAX_RETRIES = 3;
    private final NotificationPersistenceService notificationPersistenceService;
    private final NotificationService notificationService;
    private final TransactionTemplate transactionTemplate;
    private final List<String> channels;

    public NotificationDeliveryWorker(
            NotificationPersistenceService notificationPersistenceService,
            NotificationService notificationService,
            TransactionTemplate transactionTemplate,
            NotificationFactory notificationFactory) {
        this.notificationPersistenceService = notificationPersistenceService;
        this.notificationService = notificationService;
        this.transactionTemplate = transactionTemplate;
        this.channels = notificationFactory.availableChannels().stream().map(Enum::name).toList();
    }

    @Scheduled(fixedDelayString = "${app.delivery.poll-delay}")
    public void deliverNext() {
        if (channels.isEmpty()) {
            return;
        }
        transactionTemplate.executeWithoutResult(transaction ->
                notificationPersistenceService.lockNextDelivery(channels, LocalDateTime.now())
                        .ifPresent(this::deliver));
    }

    private void deliver(NotificationDeliveryEntity delivery) {
        try {
            if (notificationService.send(delivery.getChannel(), delivery.getNotification())) {
                delivery.setStatus(NotificationStatus.SENT);
                delivery.setSentAt(LocalDateTime.now());
                delivery.setNextAttemptAt(null);
            } else if (delivery.getNotification().getCreatedAt().plusDays(1).isAfter(LocalDateTime.now())) {
                // Legacy pending deliveries may precede the initial contacts snapshot.
                delivery.setNextAttemptAt(LocalDateTime.now().plusMinutes(5));
            } else {
                markFailed(delivery);
            }
        } catch (NotificationDeliveryException exception) {
            log.warn("{} delivery {} failed with {}", delivery.getChannel(), delivery.getUuid(),
                    exception.getMessage());
            if (delivery.getRetryCount() >= MAX_RETRIES) {
                markFailed(delivery);
            } else {
                delivery.setRetryCount(delivery.getRetryCount() + 1);
                long delaySeconds = Math.max(60L * delivery.getRetryCount(), exception.getRetryAfterSeconds());
                delivery.setNextAttemptAt(LocalDateTime.now().plusSeconds(delaySeconds));
            }
        }
    }

    private void markFailed(NotificationDeliveryEntity delivery) {
        delivery.setStatus(NotificationStatus.FAILED);
        delivery.setNextAttemptAt(null);
    }
}
