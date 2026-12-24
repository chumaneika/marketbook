package org.magasbook.order.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.order.model.OrderEntity;
import org.magasbook.order.model.StatusOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    Optional<OrderEntity> findByUuid(UUID uuid);

    Optional<OrderEntity> findByUserUuidAndStatus(UUID userUuid, StatusOrder status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OrderEntity> findForUpdateByUuidAndUserUuid(UUID uuid, UUID userUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select cart from OrderEntity cart
            where cart.status = :status
              and exists (
                  select 1 from OrderItemEntity cartItem
                  where cartItem.order = cart and cartItem.productUuid = :productId and cartItem.quantity > 0
              )
            order by cart.id
            """)
    List<OrderEntity> findCartsContainingProductForUpdate(@Param("status") StatusOrder status,
            @Param("productId") UUID productId);

    @Modifying
    @Query(value = """
            INSERT INTO orders (uuid, user_uuid, cost, status)
            VALUES (:uuid, :userUuid, 0, 'WAITING')
            ON CONFLICT (user_uuid) WHERE status = 'WAITING'
            DO UPDATE SET user_uuid = EXCLUDED.user_uuid
            """, nativeQuery = true)
    void ensureWaitingCart(@Param("uuid") UUID uuid, @Param("userUuid") UUID userUuid);
}
