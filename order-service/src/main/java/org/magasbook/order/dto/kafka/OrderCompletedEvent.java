package org.magasbook.order.dto.kafka;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record OrderCompletedEvent(UUID orderId, UUID userId, List<UUID> productIds) {
    public OrderCompletedEvent {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(userId, "userId");
        productIds = List.copyOf(productIds);
    }
}
