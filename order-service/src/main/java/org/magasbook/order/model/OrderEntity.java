package org.magasbook.order.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.magasbook.order.exception.ResourceNotFoundException;

@Entity
@Table(name = "orders")
@Getter
@Setter
public class OrderEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    @Setter(AccessLevel.NONE)
    private UUID uuid = UUID.randomUUID();

    @Column(name = "user_uuid", nullable = false)
    private UUID userUuid;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItemEntity> orderItems = new ArrayList<>();

    @Column(nullable = false)
    private Long cost = 0L;

    @Column(name = "placed_at")
    private Instant placedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusOrder status = StatusOrder.WAITING;

    public OrderItemEntity getItem(UUID itemId) {
        return orderItems.stream()
                .filter(item -> item.getUuid().equals(itemId))
                .findFirst().orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
    }

    public OrderItemEntity getOrAddItem(UUID productId) {
        for (OrderItemEntity item : orderItems) {
            if (productId.equals(item.getProductUuid())) {
                return item;
            }
        }
        var item = new OrderItemEntity();
        item.setOrder(this);
        item.setProductUuid(productId);
        item.setQuantity(0);
        orderItems.add(item);
        return item;
    }

    public void recalculateCost() {
        cost = orderItems.stream()
                .mapToLong(item -> (long) item.getQuantity() * item.getUnitPrice())
                .reduce(0L, Math::addExact);
    }
}
