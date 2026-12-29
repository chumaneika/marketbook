package org.magasbook.order.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.magasbook.order.model.StatusOrder;

public record OrderResponse(UUID id, UUID userId, StatusOrder status, Instant placedAt, Long cost,
        List<CartItemResponse> items) {
}
