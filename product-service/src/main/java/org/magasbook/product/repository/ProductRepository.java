package org.magasbook.product.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.product.model.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {
    Optional<ProductEntity> findByUuid(UUID uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProductEntity> findForUpdateByUuid(UUID productId);

    boolean existsByTitle(String title);

    boolean existsByTitleAndIdNot(String title, Long id);

    List<ProductEntity> findByQuantityLessThanEqual(int quantity);
}
