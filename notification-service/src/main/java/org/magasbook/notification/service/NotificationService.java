package org.magasbook.notification.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.notification.dto.kafka.UserContactsUpdatedEvent;
import org.magasbook.notification.dto.response.NotificationResponse;
import org.magasbook.notification.exception.NotificationDeliveryException;
import org.magasbook.notification.factory.NotificationFactory;
import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationContact;
import org.magasbook.notification.model.NotificationDeliveryEntity;
import org.magasbook.notification.model.NotificationEntity;
import org.magasbook.notification.model.NotificationType;
import org.magasbook.notification.service.persistence.NotificationPersistenceService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationFactory notificationFactory;
    private final NotificationPersistenceService notificationPersistenceService;

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMyNotifications(UUID userId, Pageable pageable) {
        return notificationPersistenceService.getNotifications(userId, pageable)
                .map(item -> new NotificationResponse(item.getUuid(), item.getType(), item.getTitle(),
                        item.getMessage(), item.getCreatedAt()));
    }

    @Transactional(readOnly = true)
    public List<UUID> getSubscriptions(UUID userId) {
        return notificationPersistenceService.getSubscriptions(userId);
    }

    @Transactional
    public void subscribeToProductAvailability(UUID userId, UUID productId) {
        notificationPersistenceService.subscribe(userId, productId);
    }

    @Transactional
    public void unsubscribeFromProductAvailability(UUID userId, UUID productId) {
        notificationPersistenceService.unsubscribe(userId, productId);
    }

    @Transactional
    public void productBackInStock(UUID productId, Instant publishedAt) {
        for (var subscription : notificationPersistenceService.takeSubscriptions(productId, publishedAt)) {
            createNotification(subscription.userId(), subscription.id(), NotificationType.PRODUCT_BACK_IN_STOCK,
                    "Книга снова в наличии", "Книга " + productId + " снова доступна для заказа.");
        }
    }

    @Transactional
    public void updateContacts(UserContactsUpdatedEvent event) {
        var recipient = notificationPersistenceService.lockRecipient(event.userUuid());
        if (event.version() <= recipient.getContactsVersion()) {
            return;
        }
        recipient.replaceContacts(event.version(), event.contacts());
        notificationPersistenceService.cancelRemovedChannels(recipient);
        if (!event.contacts().isEmpty()) {
            notificationPersistenceService.findWaitingForContacts(event.userUuid(), LocalDateTime.now().minusDays(1))
                    .forEach(notification -> addDeliveries(notification, event.contacts()));
        }
    }

    @Transactional
    public void accountRegistered(UUID accountId) {
        createNotification(accountId, accountId, NotificationType.ACCOUNT_REGISTERED,
                "Регистрация завершена", "Ваш аккаунт создан. Добро пожаловать в MagasBook!");
    }

    @Transactional
    public void orderCreated(UUID userId, UUID orderId) {
        createNotification(userId, orderId, NotificationType.ORDER_CREATED,
                "Заказ оформлен", "Ваш заказ " + orderId + " оформлен.");
    }

    @Transactional
    public void orderConfirmed(UUID userId, UUID orderId) {
        createNotification(userId, orderId, NotificationType.ORDER_CONFIRMED,
                "Заказ подтверждён", "Ваш заказ " + orderId + " подтверждён.");
    }

    @Transactional
    public void orderReadyForPickup(UUID userId, UUID orderId) {
        createNotification(userId, orderId, NotificationType.ORDER_READY_FOR_PICKUP,
                "Заказ готов к выдаче", "Ваш заказ " + orderId + " готов к выдаче.");
    }

    @Transactional
    public void orderCancelled(UUID userId, UUID orderId) {
        createNotification(userId, orderId, NotificationType.ORDER_CANCELLED,
                "Заказ отменён", "Ваш заказ " + orderId + " отменён.");
    }

    @Transactional
    public void orderCompleted(UUID userId, UUID orderId) {
        createNotification(userId, orderId, NotificationType.ORDER_COMPLETED,
                "Заказ завершён", "Ваш заказ " + orderId + " завершён.");
    }

    private void createNotification(UUID userId, UUID sourceId, NotificationType type, String title, String message) {
        var recipient = notificationPersistenceService.lockRecipient(userId);
        if (notificationPersistenceService.notificationExists(type, sourceId)) {
            return;
        }

        var notification = new NotificationEntity();
        notification.setUserUuid(userId);
        notification.setSourceUuid(sourceId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        addDeliveries(notification, recipient.getContacts());
        notificationPersistenceService.saveNotification(notification);
    }

    private void addDeliveries(NotificationEntity notification, Set<NotificationContact> contacts) {
        for (var contact : contacts) {
            var delivery = new NotificationDeliveryEntity();
            delivery.setChannel(contact.channel());
            notification.addDelivery(delivery);
        }
    }

    public boolean send(NotificationChannel channel, NotificationEntity message) {
        var destination = notificationPersistenceService.findDestination(message.getUserUuid(), channel);
        if (destination.isEmpty()) {
            return false;
        }
        var strategy = notificationFactory.getStrategy(channel);
        try {
            strategy.send(message, destination.get());
        } catch (NotificationDeliveryException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new NotificationDeliveryException(exception);
        }
        return true;
    }
}
