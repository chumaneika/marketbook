package org.magasbook.notification.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.magasbook.notification.model.NotificationDeliveryEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface NotificationDeliveryRepository extends Repository<NotificationDeliveryEntity, Long> {
    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE notification_deliveries d SET status = 'CANCELLED', next_attempt_at = NULL
            FROM notifications n
            WHERE n.id = d.notification_id AND n.user_uuid = :userUuid AND d.status = 'PENDING'
              AND NOT EXISTS (
                  SELECT 1 FROM notification_contacts c
                  WHERE c.recipient_id = :recipientId AND c.channel = d.channel
              )
            """, nativeQuery = true)
    void cancelRemovedChannels(@Param("userUuid") UUID userUuid, @Param("recipientId") Long recipientId);

    @Query(value = """
            SELECT * FROM notification_deliveries
            WHERE channel IN (:channels) AND status = 'PENDING'
              AND (next_attempt_at IS NULL OR next_attempt_at <= :now)
            ORDER BY next_attempt_at NULLS FIRST, id
            LIMIT 1 FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<NotificationDeliveryEntity> lockNext(@Param("channels") List<String> channels,
                                                  @Param("now") LocalDateTime now);
}
