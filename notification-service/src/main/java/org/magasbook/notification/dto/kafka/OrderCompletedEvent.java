package org.magasbook.notification.dto.kafka;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonAlias;

public record OrderCompletedEvent(UUID orderId, @JsonAlias("buyerId") UUID userId, List<UUID> productIds) {
    public OrderCompletedEvent {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(userId, "userId");
        productIds = List.copyOf(productIds);
    }
}
