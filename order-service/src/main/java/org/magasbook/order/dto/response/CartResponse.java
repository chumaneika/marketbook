package org.magasbook.order.dto.response;

import java.util.List;
import java.util.UUID;

public record CartResponse(UUID id, Long cost, List<CartItemResponse> items) {
}
