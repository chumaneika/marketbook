package org.magasbook.order.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateCartItemRequest(@NotNull UUID itemId, @Min(1) @Max(AddCartItemRequest.MAX_QUANTITY) int quantity) {
}
