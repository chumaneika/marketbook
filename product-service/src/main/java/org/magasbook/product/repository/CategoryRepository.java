package org.magasbook.product.repository;

import java.util.Optional;
import java.util.UUID;

import org.magasbook.product.model.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<CategoryEntity, Long> {
    Optional<CategoryEntity> findByUuid(UUID uuid);
}
