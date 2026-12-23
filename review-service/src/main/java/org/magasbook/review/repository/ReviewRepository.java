package org.magasbook.review.repository;

import java.util.Optional;
import java.util.UUID;

import org.magasbook.review.model.ReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<ReviewEntity, Long> {
    Optional<ReviewEntity> findByUuid(UUID uuid);
}
