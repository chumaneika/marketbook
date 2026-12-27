package org.magasbook.notification.repository;

import java.util.UUID;

import org.magasbook.notification.model.NotificationEntity;
import org.magasbook.notification.model.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {
    boolean existsByTypeAndSourceUuid(NotificationType type, UUID sourceUuid);
}
