package org.magasbook.order.repository;

import java.util.Optional;
import java.util.UUID;

import org.magasbook.order.model.OrderItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItemEntity, Long> {
    Optional<OrderItemEntity> findByUuid(UUID uuid);
}
