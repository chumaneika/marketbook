package org.magasbook.notification.repository;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.notification.model.NotificationChannel;
import org.magasbook.notification.model.NotificationRecipientEntity;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface NotificationRecipientRepository extends Repository<NotificationRecipientEntity, Long> {
    @Modifying
    @Query(value = """
            INSERT INTO notification_recipients (user_uuid) VALUES (:userUuid)
            ON CONFLICT (user_uuid) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(@Param("userUuid") UUID userUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    NotificationRecipientEntity findByUserUuid(UUID userUuid);

    @Query("""
            select c.destination from NotificationRecipientEntity r join r.contacts c
            where r.userUuid = :userUuid and c.channel = :channel
            """)
    Optional<String> findDestination(@Param("userUuid") UUID userUuid, @Param("channel") NotificationChannel channel);
}
