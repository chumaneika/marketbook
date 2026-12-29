package org.magasbook.product.dto.request;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.PositiveOrZero;

public record ProductFilterRequest(
        @Schema(description = "Часть названия книги или имени автора") String query,
        @Schema(description = "UUID категории") UUID categoryId,
        @Schema(description = "Минимальная цена включительно") @PositiveOrZero Integer minPrice,
        @Schema(description = "Максимальная цена включительно") @PositiveOrZero Integer maxPrice,
        @Schema(description = "true — в наличии, false — отсутствуют. Без фильтра возвращаются оба варианта.")
        Boolean inStock) {
}
