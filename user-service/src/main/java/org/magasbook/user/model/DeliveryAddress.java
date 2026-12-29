package org.magasbook.user.model;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record DeliveryAddress(
        @Column(name = "uuid", nullable = false) UUID id,
        @Column(nullable = false, length = 100) String city,
        @Column(nullable = false, length = 150) String street,
        @Column(nullable = false, length = 30) String house,
        @Column(length = 20) String apartment,
        @Column(name = "postal_code", length = 20) String postalCode) {
}
