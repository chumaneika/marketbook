package org.magasbook.order.dto.kafka;

import java.util.UUID;

public record ProductBackInStockEvent(UUID productId, Integer quantity, Long version) {
}
