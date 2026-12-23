package org.magasbook.user.repository;

import java.util.Optional;
import java.util.UUID;

import org.magasbook.user.model.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByUuid(UUID uuid);
}
