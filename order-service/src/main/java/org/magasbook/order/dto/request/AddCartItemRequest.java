package org.magasbook.order.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddCartItemRequest(@NotNull UUID productId, @NotNull @Min(1) @Max(AddCartItemRequest.MAX_QUANTITY) Integer quantity) {
    public static final int MAX_QUANTITY = 10_000;
}
