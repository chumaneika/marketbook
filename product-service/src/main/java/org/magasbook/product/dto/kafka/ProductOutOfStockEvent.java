package org.magasbook.product.dto.kafka;

import java.util.UUID;

public record ProductOutOfStockEvent(UUID productId, Long version) {
}
