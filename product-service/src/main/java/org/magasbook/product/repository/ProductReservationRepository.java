package org.magasbook.product.repository;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.product.model.ProductReservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ProductReservationRepository extends JpaRepository<ProductReservationEntity, Long> {
    @Modifying
    @Query(value = """
            INSERT INTO product_reservations (order_uuid, status) VALUES (:orderId, 'RESERVED')
            ON CONFLICT (order_uuid) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(UUID orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProductReservationEntity> findForUpdateByOrderUuid(UUID orderId);
}
