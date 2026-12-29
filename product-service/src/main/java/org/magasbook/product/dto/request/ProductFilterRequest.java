package org.magasbook.product.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.PositiveOrZero;

public record ProductFilterRequest(String query, UUID categoryId, @PositiveOrZero Integer minPrice,
        @PositiveOrZero Integer maxPrice, Boolean inStock) {
}
