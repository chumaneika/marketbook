package org.magasbook.notification.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.magasbook.notification.model.NotificationEntity;
import org.magasbook.notification.model.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Long> {
    Page<NotificationEntity> findByUserUuidOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);

    boolean existsByTypeAndSourceUuid(NotificationType type, UUID sourceUuid);

    @Query("""
            select n from NotificationEntity n
            where n.userUuid = :userUuid and n.createdAt >= :since and n.deliveries is empty
            """)
    List<NotificationEntity> findWaitingForContacts(@Param("userUuid") UUID userUuid,
                                                    @Param("since") LocalDateTime since);
}
