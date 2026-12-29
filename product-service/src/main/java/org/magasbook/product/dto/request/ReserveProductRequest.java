package org.magasbook.product.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ReserveProductRequest(@NotNull UUID productId, @Positive int quantity, @PositiveOrZero int unitPrice) {
}
