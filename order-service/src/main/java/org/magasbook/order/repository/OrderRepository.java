package org.magasbook.order.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.magasbook.order.model.OrderEntity;
import org.magasbook.order.model.StatusOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    @Query(value = """
            SELECT * FROM orders WHERE status = 'PENDING' AND placed_at <= :cutoff
            ORDER BY placed_at, id LIMIT :batchSize FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OrderEntity> lockExpiredOrders(Instant cutoff, int batchSize);

    @Modifying
    @Query(value = """
            INSERT INTO product_stock_versions (product_uuid, version, available)
            VALUES (:productId, :version, :available)
            ON CONFLICT (product_uuid) DO UPDATE SET version = EXCLUDED.version, available = EXCLUDED.available
            WHERE product_stock_versions.version < EXCLUDED.version OR product_stock_versions.version = 0
            """, nativeQuery = true)
    int acceptStockVersion(@Param("productId") UUID productId, @Param("version") long version,
            @Param("available") boolean available);

    @Modifying
    @Query(value = """
            INSERT INTO product_stock_versions (product_uuid, version, available)
            VALUES (:productId, 0, true) ON CONFLICT (product_uuid) DO NOTHING
            """, nativeQuery = true)
    void ensureStockVersion(@Param("productId") UUID productId);

    @Query(value = "SELECT available FROM product_stock_versions WHERE product_uuid = :productId FOR SHARE",
            nativeQuery = true)
    boolean lockAvailability(@Param("productId") UUID productId);

    Optional<OrderEntity> findByUuidAndUserUuid(UUID uuid, UUID userUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OrderEntity> findForUpdateByUuid(UUID uuid);

    @Query("""
            select o from OrderEntity o
            where o.userUuid = :ownerId and o.status <> org.magasbook.order.model.StatusOrder.WAITING
            order by o.placedAt desc nulls last, o.id desc
            """)
    Page<OrderEntity> findOrderHistory(UUID ownerId, Pageable pageable);

    @Query("""
            select o from OrderEntity o where o.status = :status
            order by o.placedAt desc nulls last, o.id desc
            """)
    Page<OrderEntity> findByStatus(StatusOrder status, Pageable pageable);

    Optional<OrderEntity> findByUserUuidAndStatus(UUID userUuid, StatusOrder status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OrderEntity> findForUpdateByUuidAndUserUuid(UUID uuid, UUID userUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select cart from OrderEntity cart
            where cart.status = :status
              and exists (
                  select 1 from OrderItemEntity cartItem
                  where cartItem.order = cart and cartItem.productUuid = :productId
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
