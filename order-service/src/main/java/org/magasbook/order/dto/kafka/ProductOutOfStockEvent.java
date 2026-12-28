package org.magasbook.order.dto.kafka;

import java.util.Objects;
import java.util.UUID;

public record ProductOutOfStockEvent(UUID productId, Long version) {
    public ProductOutOfStockEvent {
        Objects.requireNonNull(productId, "productId");
    }
}
