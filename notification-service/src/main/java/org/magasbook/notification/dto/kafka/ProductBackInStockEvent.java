package org.magasbook.notification.dto.kafka;

import java.util.Objects;
import java.util.UUID;

public record ProductBackInStockEvent(UUID productId, int quantity, Long version) {
    public ProductBackInStockEvent {
        Objects.requireNonNull(productId, "productId");
        if (quantity <= 0) {
            throw new IllegalArgumentException("Expected a positive stock quantity");
        }
    }
}
