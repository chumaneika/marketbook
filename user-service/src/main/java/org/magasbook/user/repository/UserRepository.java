package org.magasbook.user.repository;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.user.model.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByUuid(UUID uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserEntity> findForUpdateByUuid(UUID uuid);

    @Modifying
    @Query(value = "INSERT INTO users (uuid) VALUES (:uuid) ON CONFLICT (uuid) DO NOTHING", nativeQuery = true)
    void insertDraftIfAbsent(@Param("uuid") UUID uuid);
}
