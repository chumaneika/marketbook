package org.magasbook.notification.service;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.notification.dto.kafka.UserContactsUpdatedEvent;
import org.magasbook.notification.exception.NotificationDeliveryException;
import org.magasbook.notification.factory.NotificationFactory;
import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationContact;
import org.magasbook.notification.model.NotificationDeliveryEntity;
import org.magasbook.notification.model.NotificationEntity;
import org.magasbook.notification.model.NotificationRecipientEntity;
import org.magasbook.notification.model.NotificationType;
import org.magasbook.notification.repository.NotificationDeliveryRepository;
import org.magasbook.notification.repository.NotificationRecipientRepository;
import org.magasbook.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationFactory notificationFactory;
    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository notificationRecipientRepository;
    private final NotificationDeliveryRepository notificationDeliveryRepository;

    @Transactional
    public void updateContacts(UserContactsUpdatedEvent event) {
        var recipient = lockRecipient(event.userUuid());
        if (event.version() <= recipient.getContactsVersion()) {
            return;
        }
        recipient.replaceContacts(event.version(), event.contacts());
        notificationDeliveryRepository.cancelRemovedChannels(event.userUuid(), recipient.getId());
        if (!event.contacts().isEmpty()) {
            notificationRepository.findWaitingForContacts(event.userUuid(), LocalDateTime.now().minusDays(1))
                    .forEach(notification -> addDeliveries(notification, event.contacts()));
        }
    }

    // Both Kafka topics can arrive first. Serialize contact and notification changes per user.
    private NotificationRecipientEntity lockRecipient(UUID userUuid) {
        notificationRecipientRepository.insertIfAbsent(userUuid);
        return notificationRecipientRepository.findByUserUuid(userUuid);
    }

    @Transactional
    public void accountRegistered(UUID accountId) {
        createNotification(accountId, accountId, NotificationType.ACCOUNT_REGISTERED,
                "Регистрация завершена", "Ваш аккаунт создан. Добро пожаловать в MagasBook!");
    }

    @Transactional
    public void orderCompleted(UUID userId, UUID orderId) {
        createNotification(userId, orderId, NotificationType.ORDER_COMPLETED,
                "Заказ завершён", "Ваш заказ " + orderId + " завершён.");
    }

    private void createNotification(UUID userId, UUID sourceId, NotificationType type, String title, String message) {
        var recipient = lockRecipient(userId);
        if (notificationRepository.existsByTypeAndSourceUuid(type, sourceId)) {
            return;
        }

        var notification = new NotificationEntity();
        notification.setUserUuid(userId);
        notification.setSourceUuid(sourceId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        addDeliveries(notification, recipient.getContacts());
        notificationRepository.save(notification);
    }

    private void addDeliveries(NotificationEntity notification, Set<NotificationContact> contacts) {
        for (var contact : contacts) {
            var delivery = new NotificationDeliveryEntity();
            delivery.setChannel(contact.channel());
            notification.addDelivery(delivery);
        }
    }

    public boolean send(NotificationChannel channel, NotificationEntity message) {
        var destination = notificationRecipientRepository.findDestination(message.getUserUuid(), channel);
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
