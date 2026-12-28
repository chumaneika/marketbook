package org.magasbook.notification.service.persistence;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationDeliveryEntity;
import org.magasbook.notification.model.NotificationEntity;
import org.magasbook.notification.model.NotificationRecipientEntity;
import org.magasbook.notification.model.NotificationType;
import org.magasbook.notification.repository.NotificationDeliveryRepository;
import org.magasbook.notification.repository.NotificationRecipientRepository;
import org.magasbook.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class NotificationPersistenceService {
    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository notificationRecipientRepository;
    private final NotificationDeliveryRepository notificationDeliveryRepository;

    // Both Kafka topics can arrive first. Serialize contact and notification changes per user.
    public NotificationRecipientEntity lockRecipient(UUID userUuid) {
        notificationRecipientRepository.insertIfAbsent(userUuid);
        return notificationRecipientRepository.findByUserUuid(userUuid);
    }

    public void cancelRemovedChannels(NotificationRecipientEntity recipient) {
        notificationDeliveryRepository.cancelRemovedChannels(recipient.getUserUuid(), recipient.getId());
    }

    public List<NotificationEntity> findWaitingForContacts(UUID userId, LocalDateTime since) {
        return notificationRepository.findWaitingForContacts(userId, since);
    }

    public boolean notificationExists(NotificationType type, UUID sourceId) {
        return notificationRepository.existsByTypeAndSourceUuid(type, sourceId);
    }

    public void saveNotification(NotificationEntity notification) {
        notificationRepository.save(notification);
    }

    public Optional<NotificationDeliveryEntity> lockNextDelivery(List<String> channels, LocalDateTime now) {
        return notificationDeliveryRepository.lockNext(channels, now);
    }

    @Transactional(readOnly = true)
    public Optional<String> findDestination(UUID userId, NotificationChannel channel) {
        return notificationRecipientRepository.findDestination(userId, channel);
    }
}
