package org.magasbook.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.magasbook.product.model.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {
    Optional<ProductEntity> findByUuid(UUID uuid);

    boolean existsByTitle(String title);

    boolean existsByTitleAndIdNot(String title, Long id);

    List<ProductEntity> findByQuantityLessThanEqual(int quantity);
}
