package org.magasbook.product.dto.response;

import java.time.Instant;
import java.util.UUID;

import org.magasbook.product.model.StatusProduct;

public record ProductResponse(UUID id, String title, String description, Integer price, UUID categoryId,
        String photo, String author, Integer quantity, StatusProduct status, Instant createdAt, Double weight) {
}
