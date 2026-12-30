package org.magasbook.product.dto.request;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UpdateProductRequest(
        @NotNull UUID id,
        @NotBlank @Size(min = 7, max = 30) String title,
        @NotBlank @Size(min = 30, max = 255) String description,
        @NotNull @Positive Integer price,
        @NotNull @JsonAlias("category_id") UUID categoryId,
        @NotBlank @Size(max = 255) String photo,
        @NotBlank @Size(max = 25) String author,
        @PositiveOrZero Integer quantity,
        @PositiveOrZero Integer expectedQuantity,
        @NotNull @PositiveOrZero @Max(10) Double weight) {
}
