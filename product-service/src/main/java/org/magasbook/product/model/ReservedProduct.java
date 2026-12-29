package org.magasbook.product.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record ReservedProduct(
        @Column(nullable = false) int quantity,
        @Column(name = "unit_price", nullable = false) int unitPrice) {
}
