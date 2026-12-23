package org.magasbook.review.dto.request;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReviewRequest(
        @NotNull UUID productId,
        @NotBlank @Size(min = 5, max = 128) String title,
        @NotBlank @Size(min = 5, max = 1024) String description,
        @NotNull @Min(1) @Max(5) Byte rating) {
}
