package org.magasbook.order.dto.response;

import java.util.UUID;

public record ProductSummaryResponse(UUID id, String title, Integer price, String author, String photo, Double weight) {
}
