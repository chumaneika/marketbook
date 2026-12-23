package org.magasbook.product.dto.response;

import java.util.UUID;

public record CategoryResponse(UUID id, String title, UUID parentId) {
}
