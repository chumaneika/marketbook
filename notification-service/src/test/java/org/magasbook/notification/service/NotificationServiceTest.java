package org.magasbook.notification.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.magasbook.notification.factory.NotificationFactory;
import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationContact;
import org.magasbook.notification.model.NotificationDeliveryEntity;
import org.magasbook.notification.model.NotificationEntity;
import org.magasbook.notification.model.NotificationRecipientEntity;
import org.magasbook.notification.model.NotificationType;
import org.magasbook.notification.repository.AvailabilitySubscriptionRepository.Subscription;
import org.magasbook.notification.service.persistence.NotificationPersistenceService;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {
    private final NotificationPersistenceService persistence = mock(NotificationPersistenceService.class);
    private final NotificationService service = new NotificationService(new NotificationFactory(List.of()), persistence);
    private final ArgumentCaptor<NotificationEntity> saved = ArgumentCaptor.forClass(NotificationEntity.class);
    private final UUID userId = UUID.randomUUID();

    @Test
    void repeatedOrderEventIsIgnoredButAnotherStatusCreatesItsOwnDeliveries() {
        var orderId = UUID.randomUUID();
        var recipient = new NotificationRecipientEntity();
        recipient.replaceContacts(1, Set.of(new NotificationContact(NotificationChannel.EMAIL, "test@example.com"),
                new NotificationContact(NotificationChannel.TELEGRAM, "123")));
        when(persistence.lockRecipient(userId)).thenReturn(recipient);
        when(persistence.notificationExists(NotificationType.ORDER_CREATED, orderId)).thenReturn(false, true);

        service.orderCreated(userId, orderId);
        service.orderCreated(userId, orderId);
        service.orderConfirmed(userId, orderId);

        verify(persistence, times(2)).saveNotification(saved.capture());
        assertEquals(List.of(NotificationType.ORDER_CREATED, NotificationType.ORDER_CONFIRMED),
                saved.getAllValues().stream().map(NotificationEntity::getType).toList());
        for (var notification : saved.getAllValues()) {
            assertEquals(orderId, notification.getSourceUuid());
            assertEquals(userId, notification.getUserUuid());
            assertEquals(Set.of(NotificationChannel.EMAIL, NotificationChannel.TELEGRAM),
                    notification.getDeliveries().stream().map(NotificationDeliveryEntity::getChannel)
                            .collect(Collectors.toSet()));
        }
    }

    @Test
    void restockUsesEachSubscriptionAsASeparateSourceEvenWithoutContacts() {
        var productId = UUID.randomUUID();
        var publishedAt = Instant.now();
        var first = new Subscription(UUID.randomUUID(), userId);
        var second = new Subscription(UUID.randomUUID(), UUID.randomUUID());
        when(persistence.takeSubscriptions(productId, publishedAt)).thenReturn(List.of(first, second));
        when(persistence.lockRecipient(userId)).thenReturn(new NotificationRecipientEntity());
        when(persistence.lockRecipient(second.userId())).thenReturn(new NotificationRecipientEntity());

        service.productBackInStock(productId, publishedAt);

        verify(persistence, times(2)).saveNotification(saved.capture());
        assertEquals(List.of(first, second), saved.getAllValues().stream()
                .map(item -> new Subscription(item.getSourceUuid(), item.getUserUuid())).toList());
        for (var notification : saved.getAllValues()) {
            assertEquals(NotificationType.PRODUCT_BACK_IN_STOCK, notification.getType());
            assertEquals(0, notification.getDeliveries().size());
        }
    }
}
