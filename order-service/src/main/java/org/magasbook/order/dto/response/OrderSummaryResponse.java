package org.magasbook.order.dto.response;

import java.time.Instant;
import java.util.UUID;

import org.magasbook.order.model.StatusOrder;

public record OrderSummaryResponse(UUID id, UUID userId, StatusOrder status, Instant placedAt, Long cost) {
}
