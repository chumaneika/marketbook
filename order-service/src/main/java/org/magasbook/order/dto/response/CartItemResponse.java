package org.magasbook.order.dto.response;

import java.util.UUID;

public record CartItemResponse(UUID id, UUID productId, String title, Integer price, Integer quantity,
        boolean available) {
}
