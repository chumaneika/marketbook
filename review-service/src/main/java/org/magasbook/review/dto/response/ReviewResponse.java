package org.magasbook.review.dto.response;

import java.util.UUID;

public record ReviewResponse(UUID id, UUID ownerId, UUID productId, String title, String description, Byte rating) {
}
