package org.magasbook.notification.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.notification.factory.NotificationFactory;
import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationDeliveryEntity;
import org.magasbook.notification.model.NotificationEntity;
import org.magasbook.notification.model.NotificationType;
import org.magasbook.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationFactory factory;
    private final NotificationRepository repository;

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
        if (repository.existsByTypeAndSourceUuid(type, sourceId)) {
            return;
        }

        var notification = new NotificationEntity();
        notification.setUserUuid(userId);
        notification.setSourceUuid(sourceId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        for (var channel : NotificationChannel.values()) {
            var delivery = new NotificationDeliveryEntity();
            delivery.setChannel(channel);
            notification.addDelivery(delivery);
        }
        repository.save(notification);
    }

    public void send(NotificationChannel channel, NotificationEntity message) {
        factory.getStrategy(channel).send(message);
    }
}
