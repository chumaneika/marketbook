package org.magasbook.notification.dto.kafka;

import java.util.Objects;
import java.util.UUID;

public record OrderStatusEvent(UUID orderId, UUID userId) {
    public OrderStatusEvent {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(userId, "userId");
    }
}
